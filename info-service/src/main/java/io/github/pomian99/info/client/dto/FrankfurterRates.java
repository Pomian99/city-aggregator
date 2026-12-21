package io.github.pomian99.info.client.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;

public record FrankfurterRates(String base, LocalDate date, Map<String, BigDecimal> rates) {
}
