package io.github.pomian99.weather.dto;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.assertj.core.api.Assertions.assertThat;

class WeatherConditionTest {

	@ParameterizedTest
	@CsvSource({
			"0, CLEAR",
			"2, PARTLY_CLOUDY",
			"3, CLOUDY",
			"45, FOG",
			"51, DRIZZLE",
			"63, RAIN",
			"81, RAIN",
			"75, SNOW",
			"95, THUNDERSTORM",
			"42, UNKNOWN"
	})
	void mapsWmoCodeToCondition(int code, WeatherCondition expected) {
		assertThat(WeatherCondition.fromCode(code)).isEqualTo(expected);
	}

}
