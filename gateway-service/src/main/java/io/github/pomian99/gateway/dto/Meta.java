package io.github.pomian99.gateway.dto;

import java.time.Instant;
import java.util.List;

/**
 * @param sources     external APIs that delivered data for this response
 * @param degraded    true when at least one section is missing because its service failed
 * @param unavailable sections that failed (weather, info, fx)
 */
public record Meta(Instant requestedAt, List<String> sources, boolean degraded, List<String> unavailable) {
}
