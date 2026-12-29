package io.github.pomian99.info.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Info;
import org.springframework.context.annotation.Configuration;

@Configuration
@OpenAPIDefinition(info = @Info(
		title = "City Info Aggregator - info-service",
		version = "0.1",
		description = "Internal service, called only by gateway-service. Attractions from Wikipedia and exchange rates from Frankfurter."))
public class OpenApiConfig {
}
