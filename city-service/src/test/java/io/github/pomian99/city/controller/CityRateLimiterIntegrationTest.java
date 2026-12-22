package io.github.pomian99.city.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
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

// One request per minute and no waiting for a turn, so the test does not depend on timing
@SpringBootTest(properties = {
		"resilience4j.ratelimiter.instances.nominatim.limit-refresh-period=1m",
		"resilience4j.ratelimiter.instances.nominatim.timeout-duration=0"
})
@AutoConfigureMockMvc
@EnableWireMock(@ConfigureWireMock(baseUrlProperties = "nominatim.url"))
class CityRateLimiterIntegrationTest {

	private static final String KRAKOW = """
			[{"name": "Kraków", "lat": "50.06", "lon": "19.94", "address": {"country_code": "pl"}}]
			""";

	@Autowired
	private MockMvc mockMvc;

	// One test on purpose: the limiter keeps its state between tests of the same context
	@Test
	void getCity_overNominatimLimit_servesCachedCityAndRefusesNewOne() throws Exception {
		// given
		stubFor(com.github.tomakehurst.wiremock.client.WireMock.get(urlPathEqualTo("/search"))
				.willReturn(okJson(KRAKOW)));

		// when / then: the first request uses the only permit of this minute
		mockMvc.perform(get("/internal/city").param("query", "Krakow"))
				.andExpect(status().isOk());
		// the same city comes from the cache and needs no permit
		mockMvc.perform(get("/internal/city").param("query", "Krakow"))
				.andExpect(status().isOk());
		// a new city would need a call to Nominatim: refused without calling it
		mockMvc.perform(get("/internal/city").param("query", "Gdansk"))
				.andExpect(status().isServiceUnavailable())
				.andExpect(jsonPath("$.detail").value("Request limit for an external API reached, try again later"));
		verify(exactly(1), getRequestedFor(urlPathEqualTo("/search")));
	}

}
