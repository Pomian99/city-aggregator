package io.github.pomian99.info.config;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.caffeine.CaffeineCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;

/**
 * In-memory caches for external API answers, each with its own time to live (cache.ttl.* in
 * application.properties). Errors are never cached: only a successful answer is stored.
 */
@Configuration
@EnableCaching
public class CacheConfig {

	public static final String ATTRACTIONS = "attractions";
	public static final String RATES = "rates";

	// Upper bound per cache, so memory stays bounded however many different requests arrive
	private static final int MAX_ENTRIES = 1_000;

	@Bean
	public CacheManager cacheManager(@Value("${cache.ttl.attractions}") Duration attractionsTtl,
			@Value("${cache.ttl.rates}") Duration ratesTtl) {
		CaffeineCacheManager cacheManager = new CaffeineCacheManager() {
			@Override
			protected org.springframework.cache.Cache adaptCaffeineCache(String name, Cache<Object, Object> cache) {
				return new LoggingCaffeineCache(name, cache, isAllowNullValues());
			}
		};
		cacheManager.registerCustomCache(ATTRACTIONS, newCache(attractionsTtl));
		cacheManager.registerCustomCache(RATES, newCache(ratesTtl));
		return cacheManager;
	}

	// recordStats() feeds hit and miss counts to the cache.gets metric in /actuator/metrics
	private static Cache<Object, Object> newCache(Duration ttl) {
		return Caffeine.newBuilder()
				.expireAfterWrite(ttl)
				.maximumSize(MAX_ENTRIES)
				.recordStats()
				.build();
	}

}
