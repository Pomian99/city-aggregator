package io.github.pomian99.info.service;

import io.github.pomian99.info.client.WikipediaClient;
import io.github.pomian99.info.client.dto.WikipediaResponse;
import io.github.pomian99.info.dto.Attraction;
import io.github.pomian99.info.exception.ExternalApiException;
import io.github.pomian99.info.mapper.AttractionMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.util.Comparator;
import java.util.List;

@Service
public class AttractionService {

	private final WikipediaClient wikipediaClient;
	private final AttractionMapper attractionMapper;
	private final String urlTemplate;

	public AttractionService(WikipediaClient wikipediaClient, AttractionMapper attractionMapper,
			@Value("${wikipedia.url-template}") String urlTemplate) {
		this.wikipediaClient = wikipediaClient;
		this.attractionMapper = attractionMapper;
		this.urlTemplate = urlTemplate;
	}

	public List<Attraction> findNearby(double lat, double lon, String lang, int limit) {
		WikipediaResponse response = wikipediaClient.searchNearby(wikipediaUri(lang), lat + "|" + lon, limit);
		return pagesOf(response).stream()
				.sorted(Comparator.comparingInt(WikipediaResponse.Page::index))
				.limit(limit)
				.map(attractionMapper::toAttraction)
				.toList();
	}

	private URI wikipediaUri(String lang) {
		return URI.create(urlTemplate.replace("{lang}", lang));
	}

	// Wikipedia omits "query" entirely when nothing is found nearby
	private List<WikipediaResponse.Page> pagesOf(WikipediaResponse response) {
		if (response != null && response.error() != null) {
			throw new ExternalApiException("Wikipedia error: " + response.error().code());
		}
		if (response == null || response.query() == null || response.query().pages() == null) {
			return List.of();
		}
		return response.query().pages();
	}

}
