package io.github.pomian99.info.controller;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.cache.CacheManager;
import org.springframework.test.web.servlet.MockMvc;
import org.wiremock.spring.ConfigureWireMock;
import org.wiremock.spring.EnableWireMock;

import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.havingExactly;
import static com.github.tomakehurst.wiremock.client.WireMock.notFound;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.stubFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@EnableWireMock(@ConfigureWireMock(baseUrlProperties = "frankfurter.url"))
class FxControllerIntegrationTest {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private CacheManager cacheManager;

	// Spring keeps one context (and so one cache) for many tests: start every test empty
	@BeforeEach
	void clearCaches() {
		cacheManager.getCacheNames().forEach(name -> cacheManager.getCache(name).clear());
	}

	@Test
	void returnsRatesOfLocalCurrency() throws Exception {
		// havingExactly: "to" must arrive as ONE value "EUR,USD", not split into to=EUR&to=USD
		stubFor(com.github.tomakehurst.wiremock.client.WireMock.get(urlPathEqualTo("/v1/latest"))
				.withQueryParam("from", equalTo("PLN"))
				.withQueryParam("to", havingExactly("EUR,USD"))
				.willReturn(okJson("""
						{"amount": 1.0, "base": "PLN", "date": "2026-12-18", "rates": {"EUR": 0.22531, "USD": 0.24117}}
						""")));

		mockMvc.perform(get("/internal/fx").param("country", "PL"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.localCurrency").value("PLN"))
				.andExpect(jsonPath("$.rates.EUR").value(0.22531))
				.andExpect(jsonPath("$.rates.USD").value(0.24117))
				.andExpect(jsonPath("$.date").value("2026-12-18"))
				.andExpect(jsonPath("$.source").value("Frankfurter"));
	}

	@Test
	void returns404WhenFrankfurterDoesNotKnowCurrency() throws Exception {
		stubFor(com.github.tomakehurst.wiremock.client.WireMock.get(urlPathEqualTo("/v1/latest"))
				.withQueryParam("from", equalTo("VND"))
				.willReturn(notFound().withBody("{\"message\": \"not found\"}")));

		mockMvc.perform(get("/internal/fx").param("country", "VN"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.detail").value("Exchange rates not available for currency: VND"));
	}

	@Test
	void returns404ForUnknownCountry() throws Exception {
		mockMvc.perform(get("/internal/fx").param("country", "XX"))
				.andExpect(status().isNotFound());
	}

	@Test
	void returns400ForInvalidCountryCode() throws Exception {
		mockMvc.perform(get("/internal/fx").param("country", "POL"))
				.andExpect(status().isBadRequest());
	}

}
