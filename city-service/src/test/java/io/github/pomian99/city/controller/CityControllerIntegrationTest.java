package io.github.pomian99.city.controller;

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
class CityControllerIntegrationTest {

	private static final String KRAKOW_RESPONSE = """
			[{
			  "place_id": 179222509,
			  "name": "Kraków",
			  "lat": "50.0619474",
			  "lon": "19.9368564",
			  "addresstype": "city",
			  "address": {"city": "Kraków", "country": "Poland", "country_code": "pl"}
			}]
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
	void returnsCityFromNominatim() throws Exception {
		stubFor(com.github.tomakehurst.wiremock.client.WireMock.get(urlPathEqualTo("/search"))
				.withQueryParam("q", equalTo("Krakow"))
				.willReturn(okJson(KRAKOW_RESPONSE)));

		mockMvc.perform(get("/internal/city").param("query", "Krakow"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.name").value("Kraków"))
				.andExpect(jsonPath("$.country").value("PL"))
				.andExpect(jsonPath("$.lat").value(50.0619474))
				.andExpect(jsonPath("$.lon").value(19.9368564));

		verify(getRequestedFor(urlPathEqualTo("/search"))
				.withQueryParam("featureType", equalTo("city"))
				.withQueryParam("format", equalTo("jsonv2"))
				.withHeader("User-Agent", equalTo("city-info-demo/0.1")));
	}

	@Test
	void returns404WhenCityNotFound() throws Exception {
		stubFor(com.github.tomakehurst.wiremock.client.WireMock.get(urlPathEqualTo("/search"))
				.withQueryParam("q", equalTo("Qwxzyvb"))
				.willReturn(okJson("[]")));

		mockMvc.perform(get("/internal/city").param("query", "Qwxzyvb"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.detail").value("City not found: Qwxzyvb"));
	}

	@Test
	void returns400WhenQueryIsBlank() throws Exception {
		mockMvc.perform(get("/internal/city").param("query", " "))
				.andExpect(status().isBadRequest());
	}

	@Test
	void returns400WhenQueryIsMissing() throws Exception {
		mockMvc.perform(get("/internal/city"))
				.andExpect(status().isBadRequest());
	}

}
