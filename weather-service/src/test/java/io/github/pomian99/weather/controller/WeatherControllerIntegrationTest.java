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

import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.getRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.havingExactly;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.stubFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static com.github.tomakehurst.wiremock.client.WireMock.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@EnableWireMock(@ConfigureWireMock(baseUrlProperties = "open-meteo.url"))
class WeatherControllerIntegrationTest {

	private static final String FORECAST_RESPONSE = """
			{
			  "latitude": 50.064266,
			  "longitude": 19.923676,
			  "current": {"time": "2026-12-21T08:30", "temperature_2m": 8.4, "apparent_temperature": 7.2, "weather_code": 51},
			  "hourly": {
			    "time": ["2026-12-21T08:00", "2026-12-21T09:00"],
			    "temperature_2m": [8.5, 8.4]
			  }
			}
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
	void returnsWeatherFromOpenMeteo() throws Exception {
		stubFor(com.github.tomakehurst.wiremock.client.WireMock.get(urlPathEqualTo("/v1/forecast"))
				.willReturn(okJson(FORECAST_RESPONSE)));

		mockMvc.perform(get("/internal/weather").param("lat", "50.06").param("lon", "19.94"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.temp").value(8.4))
				.andExpect(jsonPath("$.feelsLike").value(7.2))
				.andExpect(jsonPath("$.condition").value("DRIZZLE"))
				.andExpect(jsonPath("$.forecastHours.length()").value(2))
				.andExpect(jsonPath("$.forecastHours[0].t").value("2026-12-21T08:00:00Z"))
				.andExpect(jsonPath("$.forecastHours[0].temp").value(8.5));

		// Feign splits comma-separated values into repeated query parameters
		verify(getRequestedFor(urlPathEqualTo("/v1/forecast"))
				.withQueryParam("latitude", equalTo("50.06"))
				.withQueryParam("longitude", equalTo("19.94"))
				.withQueryParam("temperature_unit", equalTo("celsius"))
				.withQueryParam("current", havingExactly("temperature_2m", "apparent_temperature", "weather_code"))
				.withQueryParam("forecast_hours", equalTo("24"))
				.withQueryParam("timezone", equalTo("UTC")));
	}

	@Test
	void usesFahrenheitForImperialUnits() throws Exception {
		stubFor(com.github.tomakehurst.wiremock.client.WireMock.get(urlPathEqualTo("/v1/forecast"))
				.withQueryParam("temperature_unit", equalTo("fahrenheit"))
				.willReturn(okJson(FORECAST_RESPONSE)));

		mockMvc.perform(get("/internal/weather").param("lat", "50.06").param("lon", "19.94").param("units", "imperial"))
				.andExpect(status().isOk());
	}

	@Test
	void returns400WhenLatitudeIsOutOfRange() throws Exception {
		mockMvc.perform(get("/internal/weather").param("lat", "120").param("lon", "19.94"))
				.andExpect(status().isBadRequest());
	}

	@Test
	void returns400WhenUnitsAreUnsupported() throws Exception {
		mockMvc.perform(get("/internal/weather").param("lat", "50.06").param("lon", "19.94").param("units", "kelvin"))
				.andExpect(status().isBadRequest());
	}

	@Test
	void returns400WhenCoordinatesAreMissing() throws Exception {
		mockMvc.perform(get("/internal/weather"))
				.andExpect(status().isBadRequest());
	}

}
