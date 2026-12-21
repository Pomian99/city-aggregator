package io.github.pomian99.city.controller;

import io.github.pomian99.city.dto.CityResponse;
import io.github.pomian99.city.service.CityService;
import jakarta.validation.constraints.NotBlank;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/internal/city")
@RequiredArgsConstructor
public class CityController {

	private final CityService cityService;

	@GetMapping
	public CityResponse getCity(@RequestParam @NotBlank String query) {
		return cityService.findCity(query);
	}

}
