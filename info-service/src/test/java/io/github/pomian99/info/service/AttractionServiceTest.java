package io.github.pomian99.info.service;

import io.github.pomian99.info.client.ExternalApiCaller;
import io.github.pomian99.info.client.WikipediaClient;
import io.github.pomian99.info.client.dto.WikipediaResponse;
import io.github.pomian99.info.dto.Attraction;
import io.github.pomian99.info.exception.ExternalApiException;
import io.github.pomian99.info.mapper.AttractionMapper;
import io.github.pomian99.info.mapper.AttractionMapperImpl;
import io.github.resilience4j.ratelimiter.RateLimiterRegistry;
import io.github.resilience4j.retry.RetryConfig;
import io.github.resilience4j.retry.RetryRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.net.URI;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AttractionServiceTest {

	@Mock
	private WikipediaClient wikipediaClient;

	private final AttractionMapper attractionMapper = new AttractionMapperImpl();

	private AttractionService attractionService;

	@BeforeEach
	void setUp() {
		// single attempt: retry itself is covered by the integration test
		ExternalApiCaller noRetry = new ExternalApiCaller(RetryRegistry.of(RetryConfig.custom().maxAttempts(1).build()),
				RateLimiterRegistry.ofDefaults());
		attractionService = new AttractionService(wikipediaClient, attractionMapper, noRetry,
				"https://{lang}.wikipedia.org");
	}

	@Test
	void callsWikipediaInRequestedLanguageWithCoordinates() {
		attractionService.findNearby(50.06, 19.94, "en", 3);

		verify(wikipediaClient).searchNearby(URI.create("https://en.wikipedia.org"), "50.06|19.94", 3);
	}

	@Test
	void sortsPagesByDistanceIndexAndAppliesLimit() {
		when(wikipediaClient.searchNearby(any(), anyString(), anyInt())).thenReturn(response(
				page("Third", 1), page("First", -1), page("Second", 0)));

		List<Attraction> attractions = attractionService.findNearby(50.06, 19.94, "pl", 2);

		assertThat(attractions).extracting(Attraction::title).containsExactly("First", "Second");
	}

	@Test
	void returnsEmptyListWhenNothingIsNearby() {
		when(wikipediaClient.searchNearby(any(), anyString(), anyInt())).thenReturn(new WikipediaResponse(null, null));

		assertThat(attractionService.findNearby(0, -140, "pl", 3)).isEmpty();
	}

	@Test
	void throwsWhenWikipediaReportsAnError() {
		when(wikipediaClient.searchNearby(any(), anyString(), anyInt())).thenReturn(
				new WikipediaResponse(null, new WikipediaResponse.Error("maxlag", "Waiting for a database server")));

		assertThatThrownBy(() -> attractionService.findNearby(50.06, 19.94, "pl", 3))
				.isInstanceOf(ExternalApiException.class)
				.hasMessage("Wikipedia error: maxlag");
	}

	private static WikipediaResponse response(WikipediaResponse.Page... pages) {
		return new WikipediaResponse(new WikipediaResponse.Query(List.of(pages)), null);
	}

	private static WikipediaResponse.Page page(String title, int index) {
		return new WikipediaResponse.Page(title, index, "Opis", "https://pl.wikipedia.org/wiki/" + title, null);
	}

}
