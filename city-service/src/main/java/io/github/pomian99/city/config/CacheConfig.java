package io.github.pomian99.city.config;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.caffeine.CaffeineCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;

@Configuration
@EnableCaching
public class CacheConfig {

	public static final String CITIES = "cities";

	private static final int MAX_ENTRIES_PER_CACHE = 1_000;

	@Bean
	public CacheManager cacheManager(@Value("${cache.ttl.cities}") Duration citiesTtl) {
		CaffeineCacheManager cacheManager = new CaffeineCacheManager() {
			@Override
			protected org.springframework.cache.Cache adaptCaffeineCache(String name, Cache<Object, Object> cache) {
				return new LoggingCaffeineCache(name, cache, isAllowNullValues());
			}
		};
		cacheManager.registerCustomCache(CITIES, newCache(citiesTtl));
		return cacheManager;
	}

	private static Cache<Object, Object> newCache(Duration ttl) {
		return Caffeine.newBuilder()
				.expireAfterWrite(ttl)
				.maximumSize(MAX_ENTRIES_PER_CACHE)
				.recordStats()
				.build();
	}

}
