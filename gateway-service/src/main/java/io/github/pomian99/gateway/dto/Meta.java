package io.github.pomian99.gateway.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.util.List;

public record Meta(
		@Schema(description = "When the gateway received the request")
		Instant requestedAt,
		@Schema(description = "External APIs that delivered data for this response",
				example = "[\"Nominatim\", \"Open-Meteo\", \"Wikipedia\", \"Frankfurter\"]")
		List<String> sources,
		@Schema(description = "true when at least one section is missing because its service failed")
		boolean degraded,
		@Schema(description = "Sections that failed: weather, info, fx", example = "[\"weather\"]")
		List<String> unavailable) {
}
