package io.github.pomian99.info.service;

import io.github.pomian99.info.client.ExternalApiCaller;
import io.github.pomian99.info.client.WikipediaClient;
import io.github.pomian99.info.config.CacheConfig;
import io.github.pomian99.info.client.dto.WikipediaResponse;
import io.github.pomian99.info.dto.Attraction;
import io.github.pomian99.info.exception.ExternalApiException;
import io.github.pomian99.info.mapper.AttractionMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.util.Comparator;
import java.util.List;

@Service
public class AttractionService {

	private final WikipediaClient wikipediaClient;
	private final AttractionMapper attractionMapper;
	private final ExternalApiCaller externalApiCaller;
	private final String urlTemplate;

	public AttractionService(WikipediaClient wikipediaClient, AttractionMapper attractionMapper,
			ExternalApiCaller externalApiCaller, @Value("${wikipedia.url-template}") String urlTemplate) {
		this.wikipediaClient = wikipediaClient;
		this.attractionMapper = attractionMapper;
		this.externalApiCaller = externalApiCaller;
		this.urlTemplate = urlTemplate;
	}

	// key: all arguments (lat, lon, lang, limit)
	@Cacheable(cacheNames = CacheConfig.ATTRACTIONS, sync = true)
	public List<Attraction> findNearby(double lat, double lon, String lang, int limit) {
		URI uri = wikipediaUri(lang);
		// the error check runs inside the call, so an error reported in the body is retried as well
		WikipediaResponse response = externalApiCaller.call("wikipedia",
				() -> requireNoError(wikipediaClient.searchNearby(uri, lat + "|" + lon, limit)));
		return pagesOf(response).stream()
				.sorted(Comparator.comparingInt(WikipediaResponse.Page::index))
				.limit(limit)
				.map(attractionMapper::toAttraction)
				.toList();
	}

	private URI wikipediaUri(String lang) {
		return URI.create(urlTemplate.replace("{lang}", lang));
	}

	private static WikipediaResponse requireNoError(WikipediaResponse response) {
		if (response != null && response.error() != null) {
			throw new ExternalApiException("Wikipedia error: " + response.error().code());
		}
		return response;
	}

	// Wikipedia omits "query" entirely when nothing is found nearby
	private List<WikipediaResponse.Page> pagesOf(WikipediaResponse response) {
		if (response == null || response.query() == null || response.query().pages() == null) {
			return List.of();
		}
		return response.query().pages();
	}

}
