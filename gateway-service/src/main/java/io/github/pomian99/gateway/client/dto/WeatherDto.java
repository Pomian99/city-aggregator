package io.github.pomian99.gateway.client.dto;

import java.time.Instant;
import java.util.List;

public record WeatherDto(double temp, double feelsLike, String condition, List<HourlyTemperature> forecastHours) {

	public record HourlyTemperature(Instant t, double temp) {
	}

}
