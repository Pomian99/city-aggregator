package io.github.pomian99.weather.mapper;

import io.github.pomian99.weather.client.dto.OpenMeteoForecast;
import io.github.pomian99.weather.dto.HourlyTemperature;
import io.github.pomian99.weather.dto.WeatherCondition;
import io.github.pomian99.weather.dto.WeatherResponse;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class WeatherMapperTest {

	private final WeatherMapper mapper = new WeatherMapperImpl();

	@Test
	void mapsForecastToResponse() {
		OpenMeteoForecast forecast = new OpenMeteoForecast(
				new OpenMeteoForecast.Current(8.4, 7.2, 51),
				new OpenMeteoForecast.Hourly(List.of("2026-12-21T08:00", "2026-12-21T09:00"), List.of(8.5, 8.4)));

		WeatherResponse response = mapper.toResponse(forecast);

		assertThat(response).isEqualTo(new WeatherResponse(8.4, 7.2, WeatherCondition.DRIZZLE, List.of(
				new HourlyTemperature(Instant.parse("2026-12-21T08:00:00Z"), 8.5),
				new HourlyTemperature(Instant.parse("2026-12-21T09:00:00Z"), 8.4))));
	}

	@Test
	void returnsEmptyForecastWhenHourlyIsMissing() {
		assertThat(mapper.toForecastHours(null)).isEmpty();
	}

	@Test
	void pairsOnlyAsManyHoursAsBothListsHave() {
		OpenMeteoForecast.Hourly hourly = new OpenMeteoForecast.Hourly(
				List.of("2026-12-21T08:00", "2026-12-21T09:00"), List.of(8.5));

		assertThat(mapper.toForecastHours(hourly)).hasSize(1);
	}

}
