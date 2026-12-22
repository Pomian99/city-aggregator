package io.github.pomian99.weather.controller;

import io.github.pomian99.weather.dto.WeatherResponse;
import io.github.pomian99.weather.service.WeatherService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Pattern;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Weather", description = "Current weather and 24-hour forecast (Open-Meteo)")
@RestController
@RequestMapping("/internal/weather")
@RequiredArgsConstructor
public class WeatherController {

	private final WeatherService weatherService;

	@Operation(
			summary = "Get the current weather and the forecast for the next 24 hours",
			description = "Forecasts are cached for 10 minutes.")
	@ApiResponses({
			@ApiResponse(responseCode = "200", description = "Weather found"),
			@ApiResponse(
					responseCode = "400",
					description = "A parameter is missing or out of range",
					content = @Content(
							mediaType = "application/problem+json",
							schema = @Schema(implementation = ProblemDetail.class)
					)),
			@ApiResponse(
					responseCode = "502",
					description = "Open-Meteo failed, also after retries",
					content = @Content(
							mediaType = "application/problem+json",
							schema = @Schema(implementation = ProblemDetail.class)
					))
	})
	@GetMapping
	public WeatherResponse getWeather(
			@Parameter(description = "Latitude", example = "50.06")
			@RequestParam @DecimalMin("-90") @DecimalMax("90") double lat,
			@Parameter(description = "Longitude", example = "19.94")
			@RequestParam @DecimalMin("-180") @DecimalMax("180") double lon,
			@Parameter(description = "metric: degrees Celsius, imperial: degrees Fahrenheit")
			@RequestParam(defaultValue = "metric") @Pattern(regexp = "metric|imperial") String units) {
		return weatherService.getWeather(lat, lon, units);
	}

}
