package io.github.pomian99.weather.service;

import io.github.pomian99.weather.client.ExternalApiCaller;
import io.github.pomian99.weather.client.OpenMeteoClient;
import io.github.pomian99.weather.client.dto.OpenMeteoForecast;
import io.github.pomian99.weather.dto.WeatherCondition;
import io.github.pomian99.weather.dto.WeatherResponse;
import io.github.pomian99.weather.mapper.WeatherMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.InjectMocks;
import io.github.resilience4j.ratelimiter.RateLimiterRegistry;
import io.github.resilience4j.retry.RetryConfig;
import io.github.resilience4j.retry.RetryRegistry;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class WeatherServiceTest {

	@Mock
	private OpenMeteoClient openMeteoClient;

	@Mock
	private WeatherMapper weatherMapper;

	// real caller, but with a single attempt: retry itself is covered by the integration test
	@Spy
	private ExternalApiCaller externalApiCaller =
			new ExternalApiCaller(RetryRegistry.of(RetryConfig.custom().maxAttempts(1).build()),
				RateLimiterRegistry.ofDefaults());

	@InjectMocks
	private WeatherService weatherService;

	@Test
	void returnsMappedForecast() {
		OpenMeteoForecast forecast = new OpenMeteoForecast(new OpenMeteoForecast.Current(8.4, 7.2, 51), null);
		WeatherResponse expected = new WeatherResponse(8.4, 7.2, WeatherCondition.DRIZZLE, List.of());
		when(openMeteoClient.getForecast(50.06, 19.94, "celsius")).thenReturn(forecast);
		when(weatherMapper.toResponse(forecast)).thenReturn(expected);

		assertThat(weatherService.getWeather(50.06, 19.94, "metric")).isEqualTo(expected);
	}

	@ParameterizedTest
	@CsvSource({"metric, celsius", "imperial, fahrenheit"})
	void convertsUnitsToTemperatureUnit(String units, String temperatureUnit) {
		weatherService.getWeather(50.06, 19.94, units);

		verify(openMeteoClient).getForecast(50.06, 19.94, temperatureUnit);
	}

}
