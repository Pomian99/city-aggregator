package io.github.pomian99.info.controller;

import io.github.pomian99.info.dto.FxResponse;
import io.github.pomian99.info.service.CurrencyService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Pattern;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Exchange rates", description = "Exchange rates of a country's currency (Frankfurter)")
@RestController
@RequestMapping("/internal/fx")
@RequiredArgsConstructor
public class FxController {

	private final CurrencyService currencyService;

	@Operation(
			summary = "Get the exchange rates of a country's currency",
			description = "Rates of the country's currency against PLN, EUR and USD, without the currency "
					+ "itself. Rates are cached for 1 hour.")
	@ApiResponses({
			@ApiResponse(responseCode = "200", description = "Rates found"),
			@ApiResponse(
					responseCode = "400",
					description = "country is not a two-letter code",
					content = @Content(
							mediaType = "application/problem+json",
							schema = @Schema(implementation = ProblemDetail.class)
					)),
			@ApiResponse(
					responseCode = "404",
					description = "Frankfurter has no rates for this country's currency",
					content = @Content(
							mediaType = "application/problem+json",
							schema = @Schema(implementation = ProblemDetail.class)
					)),
			@ApiResponse(
					responseCode = "502",
					description = "Frankfurter failed, also after retries",
					content = @Content(
							mediaType = "application/problem+json",
							schema = @Schema(implementation = ProblemDetail.class)
					))
	})
	@GetMapping
	public FxResponse getRates(
			@Parameter(description = "ISO 3166 country code", example = "CZ")
			@RequestParam @Pattern(regexp = "[A-Za-z]{2}") String country) {
		return currencyService.getRates(country);
	}

}
