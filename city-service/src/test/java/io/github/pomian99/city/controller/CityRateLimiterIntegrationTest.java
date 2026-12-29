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

	@Test
	void getCity_overNominatimLimit_servesCachedCityAndRefusesNewOne() throws Exception {
		// given
		stubFor(com.github.tomakehurst.wiremock.client.WireMock.get(urlPathEqualTo("/search"))
				.willReturn(okJson(KRAKOW)));

		// when / then
		mockMvc.perform(get("/internal/city").param("query", "Krakow"))
				.andExpect(status().isOk());
		mockMvc.perform(get("/internal/city").param("query", "Krakow"))
				.andExpect(status().isOk());
		mockMvc.perform(get("/internal/city").param("query", "Gdansk"))
				.andExpect(status().isServiceUnavailable())
				.andExpect(jsonPath("$.detail").value("Request limit for an external API reached, try again later"));
		verify(exactly(1), getRequestedFor(urlPathEqualTo("/search")));
	}

}
