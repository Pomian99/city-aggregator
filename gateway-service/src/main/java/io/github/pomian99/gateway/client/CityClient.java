package io.github.pomian99.gateway.client;

import io.github.pomian99.gateway.client.dto.CityDto;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@FeignClient(name = "city-service", url = "${services.city.url}")
public interface CityClient {

	@GetMapping("/internal/city")
	CityDto getCity(@RequestParam("query") String query);

}
