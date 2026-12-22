package io.github.pomian99.weather.config;

import io.github.resilience4j.core.registry.EntryAddedEvent;
import io.github.resilience4j.core.registry.EntryRemovedEvent;
import io.github.resilience4j.core.registry.EntryReplacedEvent;
import io.github.resilience4j.core.registry.RegistryEventConsumer;
import io.github.resilience4j.retry.Retry;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Logs every retry, so a slow response can be traced back to the attempts behind it.
 */
@Slf4j
@Configuration
public class RetryLoggingConfig {

	@Bean
	public RegistryEventConsumer<Retry> retryLogger() {
		return new RegistryEventConsumer<>() {

			@Override
			public void onEntryAddedEvent(EntryAddedEvent<Retry> event) {
				event.getAddedEntry().getEventPublisher()
						.onRetry(retry -> log.warn("Retrying {} (attempt {}) in {} ms: {}", retry.getName(),
								retry.getNumberOfRetryAttempts() + 1, retry.getWaitInterval().toMillis(),
								retry.getLastThrowable().toString()))
						.onError(retry -> log.error("{} failed after {} attempts: {}", retry.getName(),
								retry.getNumberOfRetryAttempts(), retry.getLastThrowable().toString()));
			}

			@Override
			public void onEntryRemovedEvent(EntryRemovedEvent<Retry> event) {
			}

			@Override
			public void onEntryReplacedEvent(EntryReplacedEvent<Retry> event) {
			}

		};
	}

}
