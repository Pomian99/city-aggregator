package io.github.pomian99.info.controller;

import io.github.pomian99.info.dto.Attraction;
import io.github.pomian99.info.service.AttractionService;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/internal/info")
@RequiredArgsConstructor
public class InfoController {

	private final AttractionService attractionService;

	@GetMapping
	public List<Attraction> getInfo(
			@RequestParam @DecimalMin("-90") @DecimalMax("90") double lat,
			@RequestParam @DecimalMin("-180") @DecimalMax("180") double lon,
			// lang becomes part of the Wikipedia host name, so only plain language codes are allowed
			@RequestParam(defaultValue = "pl") @Pattern(regexp = "[a-z]{2,3}") String lang,
			@RequestParam(defaultValue = "3") @Min(1) @Max(10) int limit) {
		return attractionService.findNearby(lat, lon, lang, limit);
	}

}
