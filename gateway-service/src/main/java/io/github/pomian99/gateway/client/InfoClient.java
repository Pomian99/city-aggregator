package io.github.pomian99.gateway.client;

import io.github.pomian99.gateway.client.dto.AttractionDto;
import io.github.pomian99.gateway.client.dto.FxDto;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

@FeignClient(name = "info-service", url = "${services.info.url}")
public interface InfoClient {

	@GetMapping("/internal/info")
	List<AttractionDto> getAttractions(@RequestParam("lat") double lat, @RequestParam("lon") double lon,
			@RequestParam("lang") String lang, @RequestParam("limit") int limit);

	@GetMapping("/internal/fx")
	FxDto getRates(@RequestParam("country") String country);

}
