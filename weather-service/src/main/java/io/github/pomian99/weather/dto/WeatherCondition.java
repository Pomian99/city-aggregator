package io.github.pomian99.weather.dto;

/**
 * Simplified weather condition based on WMO weather interpretation codes.
 */
public enum WeatherCondition {

	CLEAR,
	PARTLY_CLOUDY,
	CLOUDY,
	FOG,
	DRIZZLE,
	RAIN,
	SNOW,
	THUNDERSTORM,
	UNKNOWN;

	public static WeatherCondition fromCode(int code) {
		return switch (code) {
			case 0 -> CLEAR;
			case 1, 2 -> PARTLY_CLOUDY;
			case 3 -> CLOUDY;
			case 45, 48 -> FOG;
			case 51, 53, 55, 56, 57 -> DRIZZLE;
			case 61, 63, 65, 66, 67, 80, 81, 82 -> RAIN;
			case 71, 73, 75, 77, 85, 86 -> SNOW;
			case 95, 96, 99 -> THUNDERSTORM;
			default -> UNKNOWN;
		};
	}

}
