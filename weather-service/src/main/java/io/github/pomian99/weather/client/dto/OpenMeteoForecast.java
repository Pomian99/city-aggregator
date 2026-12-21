package io.github.pomian99.weather.client.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

public record OpenMeteoForecast(Current current, Hourly hourly) {

	public record Current(
			@JsonProperty("temperature_2m") double temperature,
			@JsonProperty("apparent_temperature") double apparentTemperature,
			@JsonProperty("weather_code") int weatherCode) {
	}

	public record Hourly(
			List<String> time,
			@JsonProperty("temperature_2m") List<Double> temperature) {
	}

}
