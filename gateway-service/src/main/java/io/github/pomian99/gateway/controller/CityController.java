package io.github.pomian99.gateway.controller;

import io.github.pomian99.gateway.dto.CityAggregateResponse;
import io.github.pomian99.gateway.service.CityAggregatorService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Cities", description = "Aggregated information about a city")
@RestController
@RequestMapping("/api/cities")
@RequiredArgsConstructor
public class CityController {

	private final CityAggregatorService cityAggregatorService;

	@Operation(
			summary = "Get aggregated information about a city",
			description = "Finds the city, then asks for its weather, nearby attractions and exchange rates in "
					+ "parallel. When one of these sections fails, the answer is 206 with the other sections, "
					+ "meta.degraded=true and the failed sections in meta.unavailable.")
	@Parameter(in = ParameterIn.HEADER, name = "X-Request-Id", required = false,
			description = "Id that ties together the logs of all services for this request; returned in the "
					+ "response header. Letters, digits and '-', at most 64 characters, otherwise a new one "
					+ "is generated.",
			schema = @Schema(type = "string", example = "demo-1"))
	@ApiResponses({
			@ApiResponse(responseCode = "200", description = "All sections are present"),
			@ApiResponse(
					responseCode = "206",
					description = "At least one section is missing because its service failed",
					content = @Content(
							mediaType = "application/json",
							schema = @Schema(implementation = CityAggregateResponse.class)
					)),
			@ApiResponse(
					responseCode = "400",
					description = "lang or units has a wrong value",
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
					responseCode = "503",
					description = "city-service is unavailable, so there is nothing to aggregate",
					content = @Content(
							mediaType = "application/problem+json",
							schema = @Schema(implementation = ProblemDetail.class)
					))
	})
	@GetMapping("/{city}")
	public ResponseEntity<CityAggregateResponse> getCity(
			@Parameter(description = "City name, in any language", example = "Kraków")
			@PathVariable @NotBlank String city,
			@Parameter(description = "Language of the attraction descriptions (Wikipedia language code)")
			@RequestParam(defaultValue = "pl") @Pattern(regexp = "[a-z]{2,3}") String lang,
			@Parameter(description = "metric: degrees Celsius, imperial: degrees Fahrenheit")
			@RequestParam(defaultValue = "metric") @Pattern(regexp = "metric|imperial") String units) {
		CityAggregateResponse response = cityAggregatorService.aggregate(city, lang, units);
		HttpStatus status = response.meta().degraded() ? HttpStatus.PARTIAL_CONTENT : HttpStatus.OK;
		return ResponseEntity.status(status).body(response);
	}

}
