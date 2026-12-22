package io.github.pomian99.info.controller;

import io.github.pomian99.info.dto.Attraction;
import io.github.pomian99.info.service.AttractionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "Attractions", description = "Places near a point, described by Wikipedia")
@RestController
@RequestMapping("/internal/info")
@RequiredArgsConstructor
public class InfoController {

	private final AttractionService attractionService;

	@Operation(
			summary = "Find Wikipedia articles about places near a point",
			description = "Searches within 10 km and returns a short description, a link and a picture when "
					+ "the article has one. An empty list means nothing was found. Results are cached for "
					+ "24 hours.")
	@ApiResponses({
			@ApiResponse(responseCode = "200", description = "Attractions found, possibly none"),
			@ApiResponse(
					responseCode = "400",
					description = "A parameter is missing or out of range",
					content = @Content(
							mediaType = "application/problem+json",
							schema = @Schema(implementation = ProblemDetail.class)
					)),
			@ApiResponse(
					responseCode = "502",
					description = "Wikipedia failed, also after retries",
					content = @Content(
							mediaType = "application/problem+json",
							schema = @Schema(implementation = ProblemDetail.class)
					))
	})
	@GetMapping
	public List<Attraction> getInfo(
			@Parameter(description = "Latitude", example = "50.06")
			@RequestParam @DecimalMin("-90") @DecimalMax("90") double lat,
			@Parameter(description = "Longitude", example = "19.94")
			@RequestParam @DecimalMin("-180") @DecimalMax("180") double lon,
			// lang becomes part of the Wikipedia host name, so only plain language codes are allowed
			@Parameter(description = "Wikipedia language code")
			@RequestParam(defaultValue = "pl") @Pattern(regexp = "[a-z]{2,3}") String lang,
			@Parameter(description = "How many attractions to return")
			@RequestParam(defaultValue = "3") @Min(1) @Max(10) int limit) {
		return attractionService.findNearby(lat, lon, lang, limit);
	}

}
