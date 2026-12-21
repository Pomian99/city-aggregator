package io.github.pomian99.city.client;

import io.github.pomian99.city.client.dto.NominatimPlace;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

@FeignClient(name = "nominatim", url = "${nominatim.url}")
public interface NominatimClient {

	@GetMapping(value = "/search", params = {
			"format=jsonv2",
			"addressdetails=1",
			"featureType=city",
			"accept-language=en",
			"limit=1"
	})
	List<NominatimPlace> search(@RequestParam("q") String query);

}
