package io.github.pomian99.weather.dto;

import java.time.Instant;

public record HourlyTemperature(Instant t, double temp) {
}
