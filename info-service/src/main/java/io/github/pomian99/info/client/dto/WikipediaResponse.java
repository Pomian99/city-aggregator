package io.github.pomian99.info.client.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

public record WikipediaResponse(Query query, Error error) {

	public record Query(List<Page> pages) {
	}

	public record Page(String title, int index, String extract,
			@JsonProperty("fullurl") String fullUrl, Thumbnail thumbnail) {
	}

	public record Thumbnail(String source) {
	}

	public record Error(String code, String info) {
	}

}
