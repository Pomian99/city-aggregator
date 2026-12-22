package io.github.pomian99.gateway.controller;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.wiremock.spring.ConfigureWireMock;
import org.wiremock.spring.EnableWireMock;

import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.getRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.stubFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static com.github.tomakehurst.wiremock.client.WireMock.verify;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * The request id must reach every internal service, also the three called in parallel on
 * other threads (see MdcPropagation).
 */
@SpringBootTest(properties = "resilience4j.timelimiter.configs.default.timeout-duration=1s")
@AutoConfigureMockMvc
@EnableWireMock(@ConfigureWireMock(baseUrlProperties = {"services.city.url", "services.weather.url", "services.info.url"}))
class RequestIdIntegrationTest {

	private static final String[] SERVICE_PATHS = {"/internal/city", "/internal/weather", "/internal/info", "/internal/fx"};

	@Autowired
	private MockMvc mockMvc;

	@BeforeEach
	void stubServices() {
		stubFor(com.github.tomakehurst.wiremock.client.WireMock.get(urlPathEqualTo("/internal/city"))
				.willReturn(okJson(StubResponses.CITY)));
		stubFor(com.github.tomakehurst.wiremock.client.WireMock.get(urlPathEqualTo("/internal/weather"))
				.willReturn(okJson(StubResponses.WEATHER)));
		stubFor(com.github.tomakehurst.wiremock.client.WireMock.get(urlPathEqualTo("/internal/info"))
				.willReturn(okJson(StubResponses.INFO)));
		stubFor(com.github.tomakehurst.wiremock.client.WireMock.get(urlPathEqualTo("/internal/fx"))
				.willReturn(okJson(StubResponses.FX)));
	}

	@Test
	void getCity_clientSendsRequestId_passesItToAllServices() throws Exception {
		// when
		mockMvc.perform(get("/api/cities/Krakow").header("X-Request-Id", "client-id-42"))
				.andExpect(status().isOk())
				.andExpect(header().string("X-Request-Id", "client-id-42"));

		// then
		verifyAllServicesGot("client-id-42");
	}

	@Test
	void getCity_noRequestId_generatesOneAndPassesItToAllServices() throws Exception {
		// when
		String requestId = mockMvc.perform(get("/api/cities/Krakow"))
				.andExpect(status().isOk())
				.andReturn().getResponse().getHeader("X-Request-Id");

		// then
		assertThat(requestId).matches("[0-9a-f]{8}");
		verifyAllServicesGot(requestId);
	}

	@Test
	void getCity_requestIdWithUnsafeCharacters_isReplaced() throws Exception {
		String requestId = mockMvc.perform(get("/api/cities/Krakow").header("X-Request-Id", "fake] ERROR something"))
				.andExpect(status().isOk())
				.andReturn().getResponse().getHeader("X-Request-Id");

		assertThat(requestId).matches("[0-9a-f]{8}");
		verifyAllServicesGot(requestId);
	}

	private static void verifyAllServicesGot(String requestId) {
		for (String path : SERVICE_PATHS) {
			verify(getRequestedFor(urlPathEqualTo(path)).withHeader("X-Request-Id", equalTo(requestId)));
		}
	}

}
