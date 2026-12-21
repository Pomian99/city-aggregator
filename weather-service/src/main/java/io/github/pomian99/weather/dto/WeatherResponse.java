package io.github.pomian99.weather.dto;

import java.util.List;

public record WeatherResponse(double temp, double feelsLike, WeatherCondition condition,
		List<HourlyTemperature> forecastHours) {
}
