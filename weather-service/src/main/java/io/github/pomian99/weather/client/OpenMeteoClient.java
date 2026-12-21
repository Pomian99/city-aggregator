package io.github.pomian99.weather.client;

import io.github.pomian99.weather.client.dto.OpenMeteoForecast;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@FeignClient(name = "open-meteo", url = "${open-meteo.url}")
public interface OpenMeteoClient {

	@GetMapping(value = "/v1/forecast", params = {
			"current=temperature_2m,apparent_temperature,weather_code",
			"hourly=temperature_2m",
			"forecast_hours=24",
			"timezone=UTC"
	})
	OpenMeteoForecast getForecast(@RequestParam("latitude") double lat,
			@RequestParam("longitude") double lon,
			@RequestParam("temperature_unit") String temperatureUnit);

}
