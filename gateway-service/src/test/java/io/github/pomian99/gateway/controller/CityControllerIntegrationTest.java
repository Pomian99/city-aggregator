package io.github.pomian99.gateway.controller;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.wiremock.spring.ConfigureWireMock;
import org.wiremock.spring.EnableWireMock;

import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.notFound;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.serverError;
import static com.github.tomakehurst.wiremock.client.WireMock.stubFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * One WireMock server stands in for all three internal services; their paths do not overlap.
 */
@SpringBootTest(properties = "resilience4j.timelimiter.configs.default.timeout-duration=1s")
@AutoConfigureMockMvc
@EnableWireMock(@ConfigureWireMock(baseUrlProperties = {"services.city.url", "services.weather.url", "services.info.url"}))
class CityControllerIntegrationTest {

	@Autowired
	private MockMvc mockMvc;

	@BeforeEach
	void stubHappyPath() {
		stubFor(com.github.tomakehurst.wiremock.client.WireMock.get(urlPathEqualTo("/internal/city"))
				.withQueryParam("query", equalTo("Krakow"))
				.willReturn(okJson(StubResponses.CITY)));
		stubFor(com.github.tomakehurst.wiremock.client.WireMock.get(urlPathEqualTo("/internal/weather"))
				.withQueryParam("lat", equalTo("50.06"))
				.withQueryParam("units", equalTo("metric"))
				.willReturn(okJson(StubResponses.WEATHER)));
		stubFor(com.github.tomakehurst.wiremock.client.WireMock.get(urlPathEqualTo("/internal/info"))
				.withQueryParam("lang", equalTo("pl"))
				.willReturn(okJson(StubResponses.INFO)));
		stubFor(com.github.tomakehurst.wiremock.client.WireMock.get(urlPathEqualTo("/internal/fx"))
				.withQueryParam("country", equalTo("PL"))
				.willReturn(okJson(StubResponses.FX)));
	}

	@Test
	void returnsFullAggregate() throws Exception {
		mockMvc.perform(get("/api/cities/Krakow"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.city.name").value("Kraków"))
				.andExpect(jsonPath("$.city.country").value("PL"))
				.andExpect(jsonPath("$.weather.temp").value(8.4))
				.andExpect(jsonPath("$.weather.forecastHours[0].t").value("2026-12-21T08:00:00Z"))
				.andExpect(jsonPath("$.info[0].title").value("Sukiennice w Krakowie"))
				.andExpect(jsonPath("$.fx.rates.EUR").value(0.22531))
				.andExpect(jsonPath("$.meta.degraded").value(false))
				.andExpect(jsonPath("$.meta.sources.length()").value(4))
				.andExpect(jsonPath("$.meta.unavailable.length()").value(0))
				.andExpect(jsonPath("$.meta.requestedAt").exists());
	}

	@Test
	void returnsPartialContentWhenWeatherServiceFails() throws Exception {
		stubFor(com.github.tomakehurst.wiremock.client.WireMock.get(urlPathEqualTo("/internal/weather"))
				.willReturn(serverError()));

		mockMvc.perform(get("/api/cities/Krakow"))
				.andExpect(status().isPartialContent())
				.andExpect(jsonPath("$.weather").doesNotExist())
				.andExpect(jsonPath("$.info[0].title").value("Sukiennice w Krakowie"))
				.andExpect(jsonPath("$.fx.localCurrency").value("PLN"))
				.andExpect(jsonPath("$.meta.degraded").value(true))
				.andExpect(jsonPath("$.meta.unavailable[0]").value("weather"));
	}

	@Test
	void returnsPartialContentWhenInfoServiceIsTooSlow() throws Exception {
		stubFor(com.github.tomakehurst.wiremock.client.WireMock.get(urlPathEqualTo("/internal/info"))
				.willReturn(okJson(StubResponses.INFO).withFixedDelay(2000)));

		mockMvc.perform(get("/api/cities/Krakow"))
				.andExpect(status().isPartialContent())
				.andExpect(jsonPath("$.info").doesNotExist())
				.andExpect(jsonPath("$.weather.temp").value(8.4))
				.andExpect(jsonPath("$.meta.unavailable[0]").value("info"));
	}

	@Test
	void missingExchangeRatesAreNotADegradation() throws Exception {
		stubFor(com.github.tomakehurst.wiremock.client.WireMock.get(urlPathEqualTo("/internal/fx"))
				.willReturn(notFound()));

		mockMvc.perform(get("/api/cities/Krakow"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.fx").doesNotExist())
				.andExpect(jsonPath("$.meta.degraded").value(false));
	}

	@Test
	void returns404WhenCityIsUnknown() throws Exception {
		stubFor(com.github.tomakehurst.wiremock.client.WireMock.get(urlPathEqualTo("/internal/city"))
				.withQueryParam("query", equalTo("Qwxzyvb"))
				.willReturn(notFound()));

		mockMvc.perform(get("/api/cities/Qwxzyvb"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.detail").value("City not found: Qwxzyvb"));
	}

	@Test
	void returns503WhenCityServiceFails() throws Exception {
		stubFor(com.github.tomakehurst.wiremock.client.WireMock.get(urlPathEqualTo("/internal/city"))
				.withQueryParam("query", equalTo("Warszawa"))
				.willReturn(serverError()));

		mockMvc.perform(get("/api/cities/Warszawa"))
				.andExpect(status().isServiceUnavailable());
	}

	@Test
	void returns400ForUnsupportedUnits() throws Exception {
		mockMvc.perform(get("/api/cities/Krakow").param("units", "kelvin"))
				.andExpect(status().isBadRequest())
				.andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON));
	}

}
