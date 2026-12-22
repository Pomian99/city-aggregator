package io.github.pomian99.info.service;

import feign.FeignException;
import io.github.pomian99.info.client.ExternalApiCaller;
import io.github.pomian99.info.client.FrankfurterClient;
import io.github.pomian99.info.config.CacheConfig;
import io.github.pomian99.info.dto.FxResponse;
import io.github.pomian99.info.exception.CurrencyNotFoundException;
import io.github.pomian99.info.mapper.FxMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.util.Currency;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CurrencyService {

	private static final List<String> TARGET_CURRENCIES = List.of("PLN", "EUR", "USD");

	private final FrankfurterClient frankfurterClient;
	private final FxMapper fxMapper;
	private final ExternalApiCaller externalApiCaller;

	// "PL" and "pl" are one entry
	@Cacheable(cacheNames = CacheConfig.RATES, key = "#countryCode.toUpperCase(T(java.util.Locale).ROOT)", sync = true)
	public FxResponse getRates(String countryCode) {
		String currency = currencyOf(countryCode);
		String symbols = TARGET_CURRENCIES.stream()
				.filter(target -> !target.equals(currency))
				.collect(Collectors.joining(","));
		try {
			return fxMapper.toResponse(
					externalApiCaller.call("frankfurter", () -> frankfurterClient.latest(currency, symbols)));
		}
		catch (FeignException.NotFound ex) {
			// Frankfurter only knows ~30 currencies (ECB reference rates)
			throw new CurrencyNotFoundException("Exchange rates not available for currency: " + currency);
		}
	}

	private String currencyOf(String countryCode) {
		Currency currency;
		try {
			currency = Currency.getInstance(Locale.of("", countryCode.toUpperCase(Locale.ROOT)));
		}
		catch (IllegalArgumentException ex) {
			throw new CurrencyNotFoundException("Unknown country: " + countryCode);
		}
		// e.g. Antarctica (AQ) has no currency
		if (currency == null) {
			throw new CurrencyNotFoundException("No currency for country: " + countryCode);
		}
		return currency.getCurrencyCode();
	}

}
