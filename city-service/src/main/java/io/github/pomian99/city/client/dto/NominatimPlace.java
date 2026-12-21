package io.github.pomian99.city.client.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public record NominatimPlace(String name, String lat, String lon, Address address) {

	public record Address(@JsonProperty("country_code") String countryCode) {
	}

}
