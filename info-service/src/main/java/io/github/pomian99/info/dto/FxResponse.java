package io.github.pomian99.info.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;

/**
 * {@code rates}: value of one unit of {@code localCurrency} in each listed currency.
 */
public record FxResponse(String localCurrency, Map<String, BigDecimal> rates, LocalDate date, String source) {
}
