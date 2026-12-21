package io.github.pomian99.gateway.client.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;

public record FxDto(String localCurrency, Map<String, BigDecimal> rates, LocalDate date, String source) {
}
