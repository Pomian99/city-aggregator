package io.github.pomian99.gateway.controller;

import io.github.pomian99.gateway.dto.CityAggregateResponse;
import io.github.pomian99.gateway.service.CityAggregatorService;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/cities")
@RequiredArgsConstructor
public class CityController {

	private final CityAggregatorService cityAggregatorService;

	/**
	 * 200 with all sections, or 206 Partial Content when a section is missing because its service failed.
	 */
	@GetMapping("/{city}")
	public ResponseEntity<CityAggregateResponse> getCity(
			@PathVariable @NotBlank String city,
			@RequestParam(defaultValue = "pl") @Pattern(regexp = "[a-z]{2,3}") String lang,
			@RequestParam(defaultValue = "metric") @Pattern(regexp = "metric|imperial") String units) {
		CityAggregateResponse response = cityAggregatorService.aggregate(city, lang, units);
		HttpStatus status = response.meta().degraded() ? HttpStatus.PARTIAL_CONTENT : HttpStatus.OK;
		return ResponseEntity.status(status).body(response);
	}

}
