package io.github.pomian99.info.service;

import feign.FeignException;
import io.github.pomian99.info.client.ExternalApiCaller;
import io.github.pomian99.info.client.FrankfurterClient;
import io.github.pomian99.info.exception.CurrencyNotFoundException;
import io.github.pomian99.info.mapper.FxMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.InjectMocks;
import io.github.resilience4j.ratelimiter.RateLimiterRegistry;
import io.github.resilience4j.retry.RetryConfig;
import io.github.resilience4j.retry.RetryRegistry;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CurrencyServiceTest {

	@Mock
	private FrankfurterClient frankfurterClient;

	@Mock
	private FxMapper fxMapper;

	// real caller, but with a single attempt: retry itself is covered by the integration test
	@Spy
	private ExternalApiCaller externalApiCaller =
			new ExternalApiCaller(RetryRegistry.of(RetryConfig.custom().maxAttempts(1).build()),
				RateLimiterRegistry.ofDefaults());

	@InjectMocks
	private CurrencyService currencyService;

	@ParameterizedTest
	@CsvSource({
			"PL, PLN, 'EUR,USD'",
			"pl, PLN, 'EUR,USD'",
			"DE, EUR, 'PLN,USD'",
			"US, USD, 'PLN,EUR'",
			"GB, GBP, 'PLN,EUR,USD'"
	})
	void asksForLocalCurrencyAgainstOtherTargets(String country, String currency, String symbols) {
		currencyService.getRates(country);

		verify(frankfurterClient).latest(currency, symbols);
	}

	@Test
	void throwsForUnknownCountry() {
		assertThatThrownBy(() -> currencyService.getRates("XX"))
				.isInstanceOf(CurrencyNotFoundException.class)
				.hasMessage("Unknown country: XX");
		verifyNoInteractions(frankfurterClient);
	}

	@Test
	void throwsForCountryWithoutCurrency() {
		assertThatThrownBy(() -> currencyService.getRates("AQ"))
				.isInstanceOf(CurrencyNotFoundException.class)
				.hasMessage("No currency for country: AQ");
	}

	@Test
	void throwsWhenFrankfurterDoesNotKnowCurrency() {
		when(frankfurterClient.latest("VND", "PLN,EUR,USD")).thenThrow(FeignException.NotFound.class);

		assertThatThrownBy(() -> currencyService.getRates("VN"))
				.isInstanceOf(CurrencyNotFoundException.class)
				.hasMessage("Exchange rates not available for currency: VND");
	}

}
