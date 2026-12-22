package io.github.pomian99.info.controller;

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
import static com.github.tomakehurst.wiremock.client.WireMock.getRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.notFound;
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
@SpringBootTest(properties = {
		"resilience4j.retry.configs.default.wait-duration=10ms",
		"resilience4j.retry.instances.wikipedia.wait-duration=10ms"
})
@AutoConfigureMockMvc
@EnableWireMock(@ConfigureWireMock(baseUrlProperties = {"wikipedia.url-template", "frankfurter.url"}))
class InfoRetryIntegrationTest {

	private static final String MAXLAG = """
			{"error": {"code": "maxlag", "info": "Waiting for a database server"}}
			""";

	private static final String PAGES = """
			{"query": {"pages": [{"title": "Sukiennice w Krakowie", "index": 0, "extract": "Opis",
			  "fullurl": "https://pl.wikipedia.org/wiki/Sukiennice_w_Krakowie"}]}}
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
	void getInfo_wikipediaReportsMaxlagOnceThenRecovers_returnsAttractions() throws Exception {
		// given: the error arrives with HTTP 200 and an error object, then the real answer
		stubFor(com.github.tomakehurst.wiremock.client.WireMock.get(urlPathEqualTo("/w/api.php"))
				.inScenario("maxlag").whenScenarioStateIs(Scenario.STARTED)
				.willReturn(okJson(MAXLAG)).willSetStateTo("recovered"));
		stubFor(com.github.tomakehurst.wiremock.client.WireMock.get(urlPathEqualTo("/w/api.php"))
				.inScenario("maxlag").whenScenarioStateIs("recovered")
				.willReturn(okJson(PAGES)));

		// when / then
		mockMvc.perform(get("/internal/info").param("lat", "50.06").param("lon", "19.94"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[0].title").value("Sukiennice w Krakowie"));
		verify(exactly(2), getRequestedFor(urlPathEqualTo("/w/api.php")));
	}

	@Test
	void getInfo_wikipediaKeepsReportingMaxlag_returnsBadGatewayAfterThreeAttempts() throws Exception {
		stubFor(com.github.tomakehurst.wiremock.client.WireMock.get(urlPathEqualTo("/w/api.php"))
				.willReturn(okJson(MAXLAG)));

		mockMvc.perform(get("/internal/info").param("lat", "50.06").param("lon", "19.94"))
				.andExpect(status().isBadGateway())
				.andExpect(jsonPath("$.detail").value("Wikipedia error: maxlag"));
		verify(exactly(3), getRequestedFor(urlPathEqualTo("/w/api.php")));
	}

	@Test
	void getRates_frankfurterUnavailable_returnsBadGatewayAfterThreeAttempts() throws Exception {
		stubFor(com.github.tomakehurst.wiremock.client.WireMock.get(urlPathEqualTo("/v1/latest"))
				.willReturn(aResponse().withStatus(503)));

		mockMvc.perform(get("/internal/fx").param("country", "PL"))
				.andExpect(status().isBadGateway())
				.andExpect(jsonPath("$.detail").value("frankfurter request failed with status 503"));
		verify(exactly(3), getRequestedFor(urlPathEqualTo("/v1/latest")));
	}

	@Test
	void getRates_unsupportedCurrency_isNotRetried() throws Exception {
		// 404 means "no rates for this currency": an answer, not a failure
		stubFor(com.github.tomakehurst.wiremock.client.WireMock.get(urlPathEqualTo("/v1/latest"))
				.willReturn(notFound()));

		mockMvc.perform(get("/internal/fx").param("country", "VN"))
				.andExpect(status().isNotFound());
		verify(exactly(1), getRequestedFor(urlPathEqualTo("/v1/latest")));
	}

}
