package io.github.pomian99.weather.service;

import io.github.pomian99.weather.client.ExternalApiCaller;
import io.github.pomian99.weather.client.OpenMeteoClient;
import io.github.pomian99.weather.config.CacheConfig;
import io.github.pomian99.weather.dto.WeatherResponse;
import io.github.pomian99.weather.mapper.WeatherMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class WeatherService {

	private final OpenMeteoClient openMeteoClient;
	private final WeatherMapper weatherMapper;
	private final ExternalApiCaller externalApiCaller;

	// key: all arguments (lat, lon, units)
	@Cacheable(cacheNames = CacheConfig.FORECASTS, sync = true)
	public WeatherResponse getWeather(double lat, double lon, String units) {
		String temperatureUnit = toTemperatureUnit(units);
		return weatherMapper.toResponse(
				externalApiCaller.call("open-meteo", () -> openMeteoClient.getForecast(lat, lon, temperatureUnit)));
	}

	private String toTemperatureUnit(String units) {
		return switch (units) {
			case "metric" -> "celsius";
			case "imperial" -> "fahrenheit";
			default -> throw new IllegalArgumentException("Unsupported units: " + units);
		};
	}

}
