package io.github.pomian99.info.client;

import io.github.pomian99.info.client.dto.WikipediaResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.net.URI;

/**
 * Every Wikipedia language has its own host, so the base URL is passed per call
 * ({@code baseUri} overrides the {@code url} below).
 */
@FeignClient(name = "wikipedia", url = "https://wikipedia.org")
public interface WikipediaClient {

	@GetMapping(value = "/w/api.php", params = {
			"action=query",
			"format=json",
			"formatversion=2",
			"generator=geosearch",
			"ggsradius=10000",
			"prop=extracts|pageimages|info",
			"exintro=1",
			"explaintext=1",
			"exsentences=2",
			"piprop=thumbnail",
			"pithumbsize=400",
			"inprop=url"
	})
	WikipediaResponse searchNearby(URI baseUri,
			@RequestParam("ggscoord") String coordinates,
			@RequestParam("ggslimit") int limit);

}
