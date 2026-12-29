package io.github.pomian99.gateway.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Info;
import org.springframework.context.annotation.Configuration;

@Configuration
@OpenAPIDefinition(info = @Info(
		title = "City Info Aggregator - gateway-service",
		version = "0.1",
		description = "The only public entry point. Aggregates city-service, weather-service and info-service."))
public class OpenApiConfig {
}
