package io.github.pomian99.weather.mapper;

import io.github.pomian99.weather.client.dto.OpenMeteoForecast;
import io.github.pomian99.weather.dto.HourlyTemperature;
import io.github.pomian99.weather.dto.WeatherCondition;
import io.github.pomian99.weather.dto.WeatherResponse;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.stream.IntStream;

@Mapper
public interface WeatherMapper {

	@Mapping(target = "temp", source = "current.temperature")
	@Mapping(target = "feelsLike", source = "current.apparentTemperature")
	@Mapping(target = "condition", source = "current.weatherCode", qualifiedByName = "toCondition")
	@Mapping(target = "forecastHours", source = "hourly")
	WeatherResponse toResponse(OpenMeteoForecast forecast);

	// Explicit qualifier: without it MapStruct would use its built-in ordinal conversion (values()[code])
	@Named("toCondition")
	default WeatherCondition toCondition(int weatherCode) {
		return WeatherCondition.fromCode(weatherCode);
	}

	/**
	 * Open-Meteo returns times and temperatures as two parallel lists; times are UTC without an offset.
	 */
	default List<HourlyTemperature> toForecastHours(OpenMeteoForecast.Hourly hourly) {
		if (hourly == null || hourly.time() == null || hourly.temperature() == null) {
			return List.of();
		}
		int size = Math.min(hourly.time().size(), hourly.temperature().size());
		return IntStream.range(0, size)
				.mapToObj(i -> new HourlyTemperature(
						LocalDateTime.parse(hourly.time().get(i)).toInstant(ZoneOffset.UTC),
						hourly.temperature().get(i)))
				.toList();
	}

}
