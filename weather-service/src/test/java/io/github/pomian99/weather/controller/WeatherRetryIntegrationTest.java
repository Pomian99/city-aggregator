package io.github.pomian99.weather.controller;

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

import static com.github.tomakehurst.wiremock.client.WireMock.badRequest;
import static com.github.tomakehurst.wiremock.client.WireMock.exactly;
import static com.github.tomakehurst.wiremock.client.WireMock.getRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.serverError;
import static com.github.tomakehurst.wiremock.client.WireMock.stubFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static com.github.tomakehurst.wiremock.client.WireMock.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "resilience4j.retry.configs.default.wait-duration=10ms")
@AutoConfigureMockMvc
@EnableWireMock(@ConfigureWireMock(baseUrlProperties = "open-meteo.url"))
class WeatherRetryIntegrationTest {

	private static final String FORECAST = """
			{"current": {"temperature_2m": 8.4, "apparent_temperature": 7.2, "weather_code": 3},
			 "hourly": {"time": ["2026-12-21T08:00"], "temperature_2m": [8.5]}}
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
	void getWeather_openMeteoFailsOnceThenRecovers_returnsWeather() throws Exception {
		// given: 500, then 200
		stubFor(com.github.tomakehurst.wiremock.client.WireMock.get(urlPathEqualTo("/v1/forecast"))
				.inScenario("recovery").whenScenarioStateIs(Scenario.STARTED)
				.willReturn(serverError()).willSetStateTo("recovered"));
		stubFor(com.github.tomakehurst.wiremock.client.WireMock.get(urlPathEqualTo("/v1/forecast"))
				.inScenario("recovery").whenScenarioStateIs("recovered")
				.willReturn(okJson(FORECAST)));

		// when / then
		mockMvc.perform(get("/internal/weather").param("lat", "50.06").param("lon", "19.94"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.condition").value("CLOUDY"));
		verify(exactly(2), getRequestedFor(urlPathEqualTo("/v1/forecast")));
	}

	@Test
	void getWeather_openMeteoKeepsFailing_returnsBadGatewayAfterThreeAttempts() throws Exception {
		stubFor(com.github.tomakehurst.wiremock.client.WireMock.get(urlPathEqualTo("/v1/forecast"))
				.willReturn(serverError()));

		mockMvc.perform(get("/internal/weather").param("lat", "50.06").param("lon", "19.94"))
				.andExpect(status().isBadGateway())
				.andExpect(jsonPath("$.detail").value("open-meteo request failed with status 500"));
		verify(exactly(3), getRequestedFor(urlPathEqualTo("/v1/forecast")));
	}

	@Test
	void getWeather_openMeteoRejectsRequest_doesNotRetry() throws Exception {
		stubFor(com.github.tomakehurst.wiremock.client.WireMock.get(urlPathEqualTo("/v1/forecast"))
				.willReturn(badRequest()));

		mockMvc.perform(get("/internal/weather").param("lat", "50.06").param("lon", "19.94"))
				.andExpect(status().isBadGateway());
		verify(exactly(1), getRequestedFor(urlPathEqualTo("/v1/forecast")));
	}

}
