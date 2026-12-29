package io.github.pomian99.city.controller;

import io.github.pomian99.city.dto.CityResponse;
import io.github.pomian99.city.service.CityService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.NotBlank;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "City", description = "Finding a city by name (Nominatim)")
@RestController
@RequestMapping("/internal/city")
@RequiredArgsConstructor
public class CityController {

	private final CityService cityService;

	@Operation(
			summary = "Find a city by name",
			description = "Returns the English name, country code and coordinates of the best match. "
					+ "Found cities are cached for 24 hours.")
	@ApiResponses({
			@ApiResponse(responseCode = "200", description = "City found"),
			@ApiResponse(
					responseCode = "400",
					description = "query is missing or blank",
					content = @Content(
							mediaType = "application/problem+json",
							schema = @Schema(implementation = ProblemDetail.class)
					)),
			@ApiResponse(
					responseCode = "404",
					description = "No city with this name exists",
					content = @Content(
							mediaType = "application/problem+json",
							schema = @Schema(implementation = ProblemDetail.class)
					)),
			@ApiResponse(
					responseCode = "502",
					description = "Nominatim failed, also after retries",
					content = @Content(
							mediaType = "application/problem+json",
							schema = @Schema(implementation = ProblemDetail.class)
					)),
			@ApiResponse(
					responseCode = "503",
					description = "Our limit of 1 request per second to Nominatim was reached",
					content = @Content(
							mediaType = "application/problem+json",
							schema = @Schema(implementation = ProblemDetail.class)
					))
	})
	@GetMapping
	public CityResponse getCity(
			@Parameter(description = "City name, in any language", example = "Kraków")
			@RequestParam @NotBlank String query) {
		return cityService.findCity(query);
	}

}
