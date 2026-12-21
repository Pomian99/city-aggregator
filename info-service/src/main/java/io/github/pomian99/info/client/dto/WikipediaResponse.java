package io.github.pomian99.info.client.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

/**
 * The MediaWiki API reports errors with HTTP 200 and an {@code error} object instead of {@code query}.
 */
public record WikipediaResponse(Query query, Error error) {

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

	public record Error(String code, String info) {
	}

}
