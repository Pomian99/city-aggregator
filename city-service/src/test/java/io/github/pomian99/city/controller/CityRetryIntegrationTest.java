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

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.exactly;
import static com.github.tomakehurst.wiremock.client.WireMock.forbidden;
import static com.github.tomakehurst.wiremock.client.WireMock.getRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.serverError;
import static com.github.tomakehurst.wiremock.client.WireMock.serviceUnavailable;
import static com.github.tomakehurst.wiremock.client.WireMock.stubFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static com.github.tomakehurst.wiremock.client.WireMock.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Short waits keep the test fast; attempts and retried errors come from application.properties
@SpringBootTest(properties = {
		"resilience4j.retry.configs.default.wait-duration=10ms",
		"spring.cloud.openfeign.client.config.default.read-timeout=200",
		// no Nominatim limit here; CityRateLimiterIntegrationTest covers it
		"resilience4j.ratelimiter.instances.nominatim.limit-for-period=1000"
})
@AutoConfigureMockMvc
@EnableWireMock(@ConfigureWireMock(baseUrlProperties = "nominatim.url"))
class CityRetryIntegrationTest {

	private static final String KRAKOW = """
			[{"name": "Kraków", "lat": "50.06", "lon": "19.94", "address": {"country_code": "pl"}}]
			""";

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
	void getCity_nominatimFailsTwiceThenRecovers_returnsCity() throws Exception {
		// given: 503, 503, then 200 (a WireMock scenario moves to the next state on each request)
		stubFor(com.github.tomakehurst.wiremock.client.WireMock.get(urlPathEqualTo("/search"))
				.inScenario("recovery").whenScenarioStateIs(Scenario.STARTED)
				.willReturn(serviceUnavailable()).willSetStateTo("second"));
		stubFor(com.github.tomakehurst.wiremock.client.WireMock.get(urlPathEqualTo("/search"))
				.inScenario("recovery").whenScenarioStateIs("second")
				.willReturn(serviceUnavailable()).willSetStateTo("third"));
		stubFor(com.github.tomakehurst.wiremock.client.WireMock.get(urlPathEqualTo("/search"))
				.inScenario("recovery").whenScenarioStateIs("third")
				.willReturn(okJson(KRAKOW)));

		// when / then
		mockMvc.perform(get("/internal/city").param("query", "Krakow"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.name").value("Kraków"));
		verify(exactly(3), getRequestedFor(urlPathEqualTo("/search")));
	}

	@Test
	void getCity_nominatimKeepsFailing_returnsBadGatewayAfterThreeAttempts() throws Exception {
		stubFor(com.github.tomakehurst.wiremock.client.WireMock.get(urlPathEqualTo("/search"))
				.willReturn(serverError()));

		mockMvc.perform(get("/internal/city").param("query", "Krakow"))
				.andExpect(status().isBadGateway())
				.andExpect(jsonPath("$.detail").value("nominatim request failed with status 500"));
		verify(exactly(3), getRequestedFor(urlPathEqualTo("/search")));
	}

	@Test
	void getCity_nominatimRateLimits_retriesThenReturnsBadGateway() throws Exception {
		stubFor(com.github.tomakehurst.wiremock.client.WireMock.get(urlPathEqualTo("/search"))
				.willReturn(aResponse().withStatus(429)));

		mockMvc.perform(get("/internal/city").param("query", "Krakow"))
				.andExpect(status().isBadGateway());
		verify(exactly(3), getRequestedFor(urlPathEqualTo("/search")));
	}

	@Test
	void getCity_nominatimTooSlow_retriesThenReturnsBadGateway() throws Exception {
		// a read timeout is a network error (RetryableException), retried like a 5xx
		stubFor(com.github.tomakehurst.wiremock.client.WireMock.get(urlPathEqualTo("/search"))
				.willReturn(okJson(KRAKOW).withFixedDelay(500)));

		mockMvc.perform(get("/internal/city").param("query", "Krakow"))
				.andExpect(status().isBadGateway())
				.andExpect(jsonPath("$.detail").value("nominatim is unreachable"));
		verify(exactly(3), getRequestedFor(urlPathEqualTo("/search")));
	}

	@Test
	void getCity_nominatimForbids_doesNotRetry() throws Exception {
		// 403 (e.g. missing User-Agent) would fail the same way again
		stubFor(com.github.tomakehurst.wiremock.client.WireMock.get(urlPathEqualTo("/search"))
				.willReturn(forbidden()));

		mockMvc.perform(get("/internal/city").param("query", "Krakow"))
				.andExpect(status().isBadGateway());
		verify(exactly(1), getRequestedFor(urlPathEqualTo("/search")));
	}

}
