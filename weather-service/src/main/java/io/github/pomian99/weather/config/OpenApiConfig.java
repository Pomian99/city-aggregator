package io.github.pomian99.weather.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Info;
import org.springframework.context.annotation.Configuration;

@Configuration
@OpenAPIDefinition(info = @Info(
		title = "City Info Aggregator - weather-service",
		version = "0.1",
		description = "Internal service, called only by gateway-service. Current weather and forecast from Open-Meteo."))
public class OpenApiConfig {
}
