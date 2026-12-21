package io.github.pomian99.gateway.controller;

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
import static com.github.tomakehurst.wiremock.client.WireMock.serverError;
import static com.github.tomakehurst.wiremock.client.WireMock.stubFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static com.github.tomakehurst.wiremock.client.WireMock.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Separate class (and Spring context), so the opened circuit does not leak into other tests.
 */
@SpringBootTest
@AutoConfigureMockMvc
@EnableWireMock(@ConfigureWireMock(baseUrlProperties = {"services.city.url", "services.weather.url", "services.info.url"}))
class CircuitBreakerIntegrationTest {

	@Autowired
	private MockMvc mockMvc;

	@Test
	void stopsCallingWeatherServiceAfterRepeatedFailures() throws Exception {
		stubFor(com.github.tomakehurst.wiremock.client.WireMock.get(urlPathEqualTo("/internal/city")).willReturn(okJson(StubResponses.CITY)));
		stubFor(com.github.tomakehurst.wiremock.client.WireMock.get(urlPathEqualTo("/internal/info")).willReturn(okJson(StubResponses.INFO)));
		stubFor(com.github.tomakehurst.wiremock.client.WireMock.get(urlPathEqualTo("/internal/fx")).willReturn(okJson(StubResponses.FX)));
		stubFor(com.github.tomakehurst.wiremock.client.WireMock.get(urlPathEqualTo("/internal/weather")).willReturn(serverError()));

		for (int i = 0; i < 8; i++) {
			mockMvc.perform(get("/api/cities/Krakow")).andExpect(status().isPartialContent());
		}

		// minimum-number-of-calls=5 with 100% failures opens the circuit; later requests skip the call
		verify(exactly(5), getRequestedFor(urlPathEqualTo("/internal/weather")));
	}

}
