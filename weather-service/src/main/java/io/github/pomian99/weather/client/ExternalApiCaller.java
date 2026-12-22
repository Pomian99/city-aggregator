package io.github.pomian99.weather.client;

import feign.FeignException;
import io.github.pomian99.weather.exception.ExternalApiException;
import io.github.resilience4j.ratelimiter.RateLimiter;
import io.github.resilience4j.ratelimiter.RateLimiterRegistry;
import io.github.resilience4j.retry.Retry;
import io.github.resilience4j.retry.RetryRegistry;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.function.Supplier;

/**
 * Calls an external API with retry (settings: resilience4j.retry.* in application.properties).
 * If a rate limiter is configured for the API (resilience4j.ratelimiter.instances.<api>), every
 * attempt, retries included, waits for its turn; a request that waits too long is refused with
 * RequestNotPermitted (503) and is not retried.
 * A 404 is an answer ("nothing found") and passes through unchanged; any other failure that is
 * still there after the last attempt becomes an {@link ExternalApiException} (502).
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ExternalApiCaller {

	private final RetryRegistry retryRegistry;
	private final RateLimiterRegistry rateLimiterRegistry;

	public <T> T call(String api, Supplier<T> request) {
		// find() only returns limiters declared in properties; other APIs are not limited
		Supplier<T> limited = rateLimiterRegistry.find(api)
				.map(limiter -> RateLimiter.decorateSupplier(limiter, request))
				.orElse(request);
		Retry retry = retryRegistry.retry(api);
		long start = System.nanoTime();
		try {
			T result = Retry.decorateSupplier(retry, limited).get();
			log.debug("{} answered in {} ms", api, millisSince(start));
			return result;
		}
		catch (FeignException.NotFound ex) {
			log.debug("{} answered 404 Not Found in {} ms", api, millisSince(start));
			throw ex;
		}
		catch (FeignException ex) {
			throw new ExternalApiException(describe(api, ex), ex);
		}
	}

	private static long millisSince(long start) {
		return (System.nanoTime() - start) / 1_000_000;
	}

	// Feign reports network errors (connection refused, timeout) with status -1
	private static String describe(String api, FeignException ex) {
		return ex.status() < 0
				? api + " is unreachable"
				: api + " request failed with status " + ex.status();
	}

}
