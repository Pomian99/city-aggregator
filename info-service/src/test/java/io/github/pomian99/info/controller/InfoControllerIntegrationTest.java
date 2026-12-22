package io.github.pomian99.info.controller;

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

// The URL template has no {lang} here, so every language goes to the same WireMock server
@SpringBootTest
@AutoConfigureMockMvc
@EnableWireMock(@ConfigureWireMock(baseUrlProperties = "wikipedia.url-template"))
class InfoControllerIntegrationTest {

	private static final String GEOSEARCH_RESPONSE = """
			{
			  "batchcomplete": true,
			  "query": {"pages": [
			    {"pageid": 2, "title": "Galeria Sztuki Polskiej XIX wieku w Sukiennicach", "index": 1,
			     "extract": "Oddział Muzeum Narodowego w Krakowie.",
			     "fullurl": "https://pl.wikipedia.org/wiki/Galeria_Sztuki_Polskiej_XIX_wieku_w_Sukiennicach"},
			    {"pageid": 1, "title": "Sukiennice w Krakowie", "index": 0,
			     "extract": "Sukiennice – zabytkowy budynek sukiennic.",
			     "fullurl": "https://pl.wikipedia.org/wiki/Sukiennice_w_Krakowie",
			     "thumbnail": {"source": "https://upload.wikimedia.org/sukiennice.jpg", "width": 400, "height": 300}}
			  ]}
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
	void returnsAttractionsOrderedByDistance() throws Exception {
		stubFor(com.github.tomakehurst.wiremock.client.WireMock.get(urlPathEqualTo("/w/api.php"))
				.willReturn(okJson(GEOSEARCH_RESPONSE)));

		mockMvc.perform(get("/internal/info").param("lat", "50.06").param("lon", "19.94").param("limit", "2"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(2))
				.andExpect(jsonPath("$[0].title").value("Sukiennice w Krakowie"))
				.andExpect(jsonPath("$[0].snippet").value("Sukiennice – zabytkowy budynek sukiennic."))
				.andExpect(jsonPath("$[0].url").value("https://pl.wikipedia.org/wiki/Sukiennice_w_Krakowie"))
				.andExpect(jsonPath("$[0].imageUrl").value("https://upload.wikimedia.org/sukiennice.jpg"))
				.andExpect(jsonPath("$[1].imageUrl").doesNotExist());

		verify(getRequestedFor(urlPathEqualTo("/w/api.php"))
				.withQueryParam("generator", equalTo("geosearch"))
				.withQueryParam("prop", equalTo("extracts|pageimages|info"))
				.withQueryParam("ggscoord", equalTo("50.06|19.94"))
				.withQueryParam("ggslimit", equalTo("2"))
				.withHeader("User-Agent", equalTo("city-info-demo/0.1")));
	}

	@Test
	void returnsEmptyListWhenNothingIsNearby() throws Exception {
		stubFor(com.github.tomakehurst.wiremock.client.WireMock.get(urlPathEqualTo("/w/api.php"))
				.willReturn(okJson("{\"batchcomplete\": true}")));

		mockMvc.perform(get("/internal/info").param("lat", "0").param("lon", "-140"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(0));
	}

	@Test
	void returns502WhenWikipediaReportsAnError() throws Exception {
		stubFor(com.github.tomakehurst.wiremock.client.WireMock.get(urlPathEqualTo("/w/api.php"))
				.willReturn(okJson("{\"error\": {\"code\": \"maxlag\", \"info\": \"Waiting for a database server\"}}")));

		mockMvc.perform(get("/internal/info").param("lat", "50.06").param("lon", "19.94"))
				.andExpect(status().isBadGateway())
				.andExpect(jsonPath("$.detail").value("Wikipedia error: maxlag"));
	}

	@Test
	void returns400ForInvalidLanguage() throws Exception {
		mockMvc.perform(get("/internal/info").param("lat", "50.06").param("lon", "19.94").param("lang", "evil.com/x"))
				.andExpect(status().isBadRequest());
	}

	@Test
	void returns400ForLimitOutOfRange() throws Exception {
		mockMvc.perform(get("/internal/info").param("lat", "50.06").param("lon", "19.94").param("limit", "50"))
				.andExpect(status().isBadRequest());
	}

}
