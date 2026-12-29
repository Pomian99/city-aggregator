package io.github.pomian99.gateway.client;

import io.github.pomian99.gateway.client.dto.WeatherDto;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@FeignClient(name = "weather-service", url = "${services.weather.url}")
public interface WeatherClient {

	@GetMapping("/internal/weather")
	WeatherDto getWeather(@RequestParam("lat") double lat, @RequestParam("lon") double lon,
			@RequestParam("units") String units);

}
