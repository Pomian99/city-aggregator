package io.github.pomian99.weather.client;

import feign.FeignException;
import io.github.pomian99.weather.exception.ExternalApiException;
import io.github.resilience4j.retry.Retry;
import io.github.resilience4j.retry.RetryRegistry;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.function.Supplier;

/**
 * Calls an external API with retry (settings: resilience4j.retry.* in application.properties).
 * A 404 is an answer ("nothing found") and passes through unchanged; any other failure that is
 * still there after the last attempt becomes an {@link ExternalApiException} (502).
 */
@Component
@RequiredArgsConstructor
public class ExternalApiCaller {

	private final RetryRegistry retryRegistry;

	public <T> T call(String api, Supplier<T> request) {
		Retry retry = retryRegistry.retry(api);
		try {
			return Retry.decorateSupplier(retry, request).get();
		}
		catch (FeignException.NotFound ex) {
			throw ex;
		}
		catch (FeignException ex) {
			throw new ExternalApiException(describe(api, ex), ex);
		}
	}

	// Feign reports network errors (connection refused, timeout) with status -1
	private static String describe(String api, FeignException ex) {
		return ex.status() < 0
				? api + " is unreachable"
				: api + " request failed with status " + ex.status();
	}

}
