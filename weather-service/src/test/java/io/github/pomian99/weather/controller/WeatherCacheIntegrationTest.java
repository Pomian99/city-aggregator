package io.github.pomian99.weather.controller;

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
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@EnableWireMock(@ConfigureWireMock(baseUrlProperties = "open-meteo.url"))
class WeatherCacheIntegrationTest {

	private static final String FORECAST = """
			{"current": {"temperature_2m": 8.4, "apparent_temperature": 7.2, "weather_code": 3},
			 "hourly": {"time": ["2026-12-21T08:00"], "temperature_2m": [8.5]}}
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
	void getWeather_samePlaceTwice_callsOpenMeteoOnce() throws Exception {
		// given
		stubFor(com.github.tomakehurst.wiremock.client.WireMock.get(urlPathEqualTo("/v1/forecast"))
				.willReturn(okJson(FORECAST)));

		// when / then
		mockMvc.perform(get("/internal/weather").param("lat", "50.06").param("lon", "19.94"))
				.andExpect(status().isOk());
		mockMvc.perform(get("/internal/weather").param("lat", "50.06").param("lon", "19.94"))
				.andExpect(status().isOk());
		verify(exactly(1), getRequestedFor(urlPathEqualTo("/v1/forecast")));
	}

	@Test
	void getWeather_otherUnits_isSeparateEntry() throws Exception {
		stubFor(com.github.tomakehurst.wiremock.client.WireMock.get(urlPathEqualTo("/v1/forecast"))
				.willReturn(okJson(FORECAST)));

		mockMvc.perform(get("/internal/weather").param("lat", "50.06").param("lon", "19.94"))
				.andExpect(status().isOk());
		mockMvc.perform(get("/internal/weather").param("lat", "50.06").param("lon", "19.94").param("units", "imperial"))
				.andExpect(status().isOk());
		verify(exactly(2), getRequestedFor(urlPathEqualTo("/v1/forecast")));
	}

}
