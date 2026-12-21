package io.github.pomian99.weather.service;

import io.github.pomian99.weather.client.OpenMeteoClient;
import io.github.pomian99.weather.dto.WeatherResponse;
import io.github.pomian99.weather.mapper.WeatherMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class WeatherService {

	private final OpenMeteoClient openMeteoClient;
	private final WeatherMapper weatherMapper;

	public WeatherResponse getWeather(double lat, double lon, String units) {
		return weatherMapper.toResponse(openMeteoClient.getForecast(lat, lon, toTemperatureUnit(units)));
	}

	private String toTemperatureUnit(String units) {
		return switch (units) {
			case "metric" -> "celsius";
			case "imperial" -> "fahrenheit";
			default -> throw new IllegalArgumentException("Unsupported units: " + units);
		};
	}

}
