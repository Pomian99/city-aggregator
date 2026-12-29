package io.github.pomian99.city.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Info;
import org.springframework.context.annotation.Configuration;

@Configuration
@OpenAPIDefinition(info = @Info(
		title = "City Info Aggregator - city-service",
		version = "0.1",
		description = "Internal service, called only by gateway-service. Finds a city by name with Nominatim."))
public class OpenApiConfig {
}
