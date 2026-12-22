package io.github.pomian99.gateway.config;

import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.core.registry.EntryAddedEvent;
import io.github.resilience4j.core.registry.EntryRemovedEvent;
import io.github.resilience4j.core.registry.EntryReplacedEvent;
import io.github.resilience4j.core.registry.RegistryEventConsumer;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Logs when a circuit breaker changes state, e.g. CLOSED -> OPEN: from then on the section is
 * skipped without calling its service, which explains a burst of partial responses.
 */
@Slf4j
@Configuration
public class CircuitBreakerLoggingConfig {

	@Bean
	public RegistryEventConsumer<CircuitBreaker> circuitBreakerLogger() {
		return new RegistryEventConsumer<>() {

			@Override
			public void onEntryAddedEvent(EntryAddedEvent<CircuitBreaker> event) {
				event.getAddedEntry().getEventPublisher()
						.onStateTransition(transition -> log.warn("Circuit breaker {}: {}",
								transition.getCircuitBreakerName(), transition.getStateTransition()));
			}

			@Override
			public void onEntryRemovedEvent(EntryRemovedEvent<CircuitBreaker> event) {
			}

			@Override
			public void onEntryReplacedEvent(EntryReplacedEvent<CircuitBreaker> event) {
			}

		};
	}

}
