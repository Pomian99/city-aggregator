package io.github.pomian99.info.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;

public record FxResponse(String localCurrency, Map<String, BigDecimal> rates, LocalDate date, String source) {
}
