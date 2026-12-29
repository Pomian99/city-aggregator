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

@Slf4j
@Component
@RequiredArgsConstructor
public class ExternalApiCaller {

	private final RetryRegistry retryRegistry;
	private final RateLimiterRegistry rateLimiterRegistry;

	public <T> T call(String api, Supplier<T> request) {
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

	private static String describe(String api, FeignException ex) {
		return isNetworkError(ex)
				? api + " is unreachable"
				: api + " request failed with status " + ex.status();
	}

	private static boolean isNetworkError(FeignException ex) {
		return ex.status() < 0;
	}

}
