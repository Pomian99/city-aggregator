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

import static com.github.tomakehurst.wiremock.client.WireMock.exactly;
import static com.github.tomakehurst.wiremock.client.WireMock.getRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.stubFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static com.github.tomakehurst.wiremock.client.WireMock.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * One WireMock server plays both Wikipedia and Frankfurter (their paths do not overlap).
 */
@SpringBootTest
@AutoConfigureMockMvc
@EnableWireMock(@ConfigureWireMock(baseUrlProperties = {"wikipedia.url-template", "frankfurter.url"}))
class InfoCacheIntegrationTest {

	private static final String PAGES = """
			{"query": {"pages": [{"title": "Sukiennice w Krakowie", "index": 0, "extract": "Opis",
			  "fullurl": "https://pl.wikipedia.org/wiki/Sukiennice_w_Krakowie"}]}}
			""";

	private static final String RATES = """
			{"base": "PLN", "date": "2026-12-21", "rates": {"EUR": 0.23, "USD": 0.25}}
			""";

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private CacheManager cacheManager;

	@BeforeEach
	void clearCaches() {
		cacheManager.getCacheNames().forEach(name -> cacheManager.getCache(name).clear());
	}

	@Test
	void getInfo_samePlaceTwice_callsWikipediaOnce() throws Exception {
		// given
		stubFor(com.github.tomakehurst.wiremock.client.WireMock.get(urlPathEqualTo("/w/api.php"))
				.willReturn(okJson(PAGES)));

		// when / then
		mockMvc.perform(get("/internal/info").param("lat", "50.06").param("lon", "19.94"))
				.andExpect(status().isOk());
		mockMvc.perform(get("/internal/info").param("lat", "50.06").param("lon", "19.94"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[0].title").value("Sukiennice w Krakowie"));
		verify(exactly(1), getRequestedFor(urlPathEqualTo("/w/api.php")));
	}

	@Test
	void getRates_countryCodeInAnyCase_callsFrankfurterOnce() throws Exception {
		stubFor(com.github.tomakehurst.wiremock.client.WireMock.get(urlPathEqualTo("/v1/latest"))
				.willReturn(okJson(RATES)));

		mockMvc.perform(get("/internal/fx").param("country", "PL"))
				.andExpect(status().isOk());
		mockMvc.perform(get("/internal/fx").param("country", "pl"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.localCurrency").value("PLN"));
		verify(exactly(1), getRequestedFor(urlPathEqualTo("/v1/latest")));
	}

}
