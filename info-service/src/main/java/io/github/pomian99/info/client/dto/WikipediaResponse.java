package io.github.pomian99.info.client.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

public record WikipediaResponse(Query query) {

	public record Query(List<Page> pages) {
	}

	/**
	 * {@code index} is the position in the geosearch result (nearest first); pages arrive unordered.
	 */
	public record Page(String title, int index, String extract,
			@JsonProperty("fullurl") String fullUrl, Thumbnail thumbnail) {
	}

	public record Thumbnail(String source) {
	}

}
