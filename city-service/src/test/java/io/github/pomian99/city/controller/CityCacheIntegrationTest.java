package io.github.pomian99.city.controller;

import com.github.tomakehurst.wiremock.stubbing.Scenario;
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
import static com.github.tomakehurst.wiremock.client.WireMock.forbidden;
import static com.github.tomakehurst.wiremock.client.WireMock.getRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.stubFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static com.github.tomakehurst.wiremock.client.WireMock.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// no Nominatim limit here; CityRateLimiterIntegrationTest covers it
@SpringBootTest(properties = "resilience4j.ratelimiter.instances.nominatim.limit-for-period=1000")
@AutoConfigureMockMvc
@EnableWireMock(@ConfigureWireMock(baseUrlProperties = "nominatim.url"))
class CityCacheIntegrationTest {

	private static final String KRAKOW = """
			[{"name": "Kraków", "lat": "50.06", "lon": "19.94", "address": {"country_code": "pl"}}]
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
	void getCity_sameCityWrittenDifferently_callsNominatimOnce() throws Exception {
		// given
		stubFor(com.github.tomakehurst.wiremock.client.WireMock.get(urlPathEqualTo("/search"))
				.willReturn(okJson(KRAKOW)));

		// when / then: the second query differs only in case and spaces
		mockMvc.perform(get("/internal/city").param("query", "Krakow"))
				.andExpect(status().isOk());
		mockMvc.perform(get("/internal/city").param("query", "  KRAKOW "))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.name").value("Kraków"));
		verify(exactly(1), getRequestedFor(urlPathEqualTo("/search")));
	}

	@Test
	void getCity_cityNotFound_isNotCached() throws Exception {
		stubFor(com.github.tomakehurst.wiremock.client.WireMock.get(urlPathEqualTo("/search"))
				.willReturn(okJson("[]")));

		mockMvc.perform(get("/internal/city").param("query", "Qwxzyvb"))
				.andExpect(status().isNotFound());
		mockMvc.perform(get("/internal/city").param("query", "Qwxzyvb"))
				.andExpect(status().isNotFound());
		verify(exactly(2), getRequestedFor(urlPathEqualTo("/search")));
	}

	@Test
	void getCity_failedCall_isNotCached() throws Exception {
		// given: the first call fails (403 is not retried), the next one succeeds
		stubFor(com.github.tomakehurst.wiremock.client.WireMock.get(urlPathEqualTo("/search"))
				.inScenario("failure").whenScenarioStateIs(Scenario.STARTED)
				.willReturn(forbidden()).willSetStateTo("fixed"));
		stubFor(com.github.tomakehurst.wiremock.client.WireMock.get(urlPathEqualTo("/search"))
				.inScenario("failure").whenScenarioStateIs("fixed")
				.willReturn(okJson(KRAKOW)));

		// when / then
		mockMvc.perform(get("/internal/city").param("query", "Krakow"))
				.andExpect(status().isBadGateway());
		mockMvc.perform(get("/internal/city").param("query", "Krakow"))
				.andExpect(status().isOk());
		verify(exactly(2), getRequestedFor(urlPathEqualTo("/search")));
	}

}
