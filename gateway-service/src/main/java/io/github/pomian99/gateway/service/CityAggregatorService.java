package io.github.pomian99.gateway.service;

import feign.FeignException;
import io.github.pomian99.gateway.client.CityClient;
import io.github.pomian99.gateway.client.InfoClient;
import io.github.pomian99.gateway.client.WeatherClient;
import io.github.pomian99.gateway.client.dto.AttractionDto;
import io.github.pomian99.gateway.client.dto.CityDto;
import io.github.pomian99.gateway.client.dto.FxDto;
import io.github.pomian99.gateway.client.dto.WeatherDto;
import io.github.pomian99.gateway.dto.CityAggregateResponse;
import io.github.pomian99.gateway.dto.Meta;
import io.github.pomian99.gateway.exception.CityNotFoundException;
import io.github.pomian99.gateway.exception.ServiceUnavailableException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.cloud.client.circuitbreaker.CircuitBreakerFactory;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.function.Supplier;

import static io.github.pomian99.gateway.config.MdcPropagation.withMdc;

@Slf4j
@Service
public class CityAggregatorService {

	private static final int ATTRACTION_LIMIT = 3;

	private final CityClient cityClient;
	private final WeatherClient weatherClient;
	private final InfoClient infoClient;
	private final CircuitBreakerFactory<?, ?> circuitBreakerFactory;
	private final ExecutorService executor;

	public CityAggregatorService(CityClient cityClient, WeatherClient weatherClient, InfoClient infoClient,
			CircuitBreakerFactory<?, ?> circuitBreakerFactory,
			@Qualifier("aggregationExecutor") ExecutorService executor) {
		this.cityClient = cityClient;
		this.weatherClient = weatherClient;
		this.infoClient = infoClient;
		this.circuitBreakerFactory = circuitBreakerFactory;
		this.executor = executor;
	}

	public CityAggregateResponse aggregate(String cityName, String lang, String units) {
		Instant requestedAt = Instant.now();
		CityDto city = findCity(cityName);

		// The other sections only need the coordinates, so they run in parallel
		CompletableFuture<SourceResult<WeatherDto>> weather =
				callAsync("weather", () -> weatherClient.getWeather(city.lat(), city.lon(), units));
		CompletableFuture<SourceResult<List<AttractionDto>>> info =
				callAsync("info", () -> infoClient.getAttractions(city.lat(), city.lon(), lang, ATTRACTION_LIMIT));
		CompletableFuture<SourceResult<FxDto>> fx =
				callAsync("fx", () -> infoClient.getRates(city.country()));
		CompletableFuture.allOf(weather, info, fx).join();

		CityAggregateResponse response = assemble(city, weather.join(), info.join(), fx.join(), requestedAt);
		if (response.meta().degraded()) {
			log.warn("Partial response for {}: unavailable {}", city.name(), response.meta().unavailable());
		}
		else {
			log.info("Full response for {} ({}) from {}", city.name(), city.country(), response.meta().sources());
		}
		return response;
	}

	/**
	 * Without the city there is nothing to aggregate, so a failure here fails the whole request.
	 */
	private CityDto findCity(String cityName) {
		return circuitBreakerFactory.create("city").run(
				withMdc(() -> cityClient.getCity(cityName)),
				throwable -> {
					if (unwrap(throwable) instanceof FeignException.NotFound) {
						throw new CityNotFoundException(cityName);
					}
					log.warn("city-service unavailable: {}", throwable.toString());
					throw new ServiceUnavailableException("City service is unavailable", throwable);
				});
	}

	private <T> CompletableFuture<SourceResult<T>> callAsync(String section, Supplier<T> call) {
		// withMdc twice: the task runs on a virtual thread, the call itself on the circuit breaker's thread
		return CompletableFuture.supplyAsync(withMdc(() -> circuitBreakerFactory.create(section).run(
				withMdc(() -> SourceResult.ok(call.get())),
				throwable -> fallback(section, throwable))), executor);
	}

	private <T> SourceResult<T> fallback(String section, Throwable throwable) {
		if (unwrap(throwable) instanceof FeignException.NotFound) {
			log.info("{}: no data", section);
			return SourceResult.empty();
		}
		log.warn("{} unavailable, returning partial response: {}", section, throwable.toString());
		return SourceResult.failed();
	}

	private static CityAggregateResponse assemble(CityDto city, SourceResult<WeatherDto> weather,
			SourceResult<List<AttractionDto>> info, SourceResult<FxDto> fx, Instant requestedAt) {
		List<String> sources = new ArrayList<>(List.of("Nominatim"));
		List<String> unavailable = new ArrayList<>();
		collect(weather, "Open-Meteo", "weather", sources, unavailable);
		collect(info, "Wikipedia", "info", sources, unavailable);
		collect(fx, "Frankfurter", "fx", sources, unavailable);

		Meta meta = new Meta(requestedAt, sources, !unavailable.isEmpty(), unavailable);
		return new CityAggregateResponse(city, weather.data(), info.data(), fx.data(), meta);
	}

	private static void collect(SourceResult<?> result, String sourceName, String section,
			List<String> sources, List<String> unavailable) {
		if (result.isOk()) {
			sources.add(sourceName);
		}
		else if (result.isFailed()) {
			unavailable.add(section);
		}
	}

	private static Throwable unwrap(Throwable throwable) {
		Throwable current = throwable;
		while (current.getCause() != null && !(current instanceof FeignException)) {
			current = current.getCause();
		}
		return current;
	}

}
