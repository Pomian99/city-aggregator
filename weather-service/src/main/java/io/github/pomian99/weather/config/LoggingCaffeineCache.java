package io.github.pomian99.weather.config;

import com.github.benmanes.caffeine.cache.Cache;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.caffeine.CaffeineCache;

import java.util.concurrent.Callable;

/**
 * Caffeine cache that logs whether an answer came from the cache or had to be loaded.
 * {@code @Cacheable(sync = true)} always goes through {@link #get(Object, Callable)}.
 */
@Slf4j
class LoggingCaffeineCache extends CaffeineCache {

	LoggingCaffeineCache(String name, Cache<Object, Object> cache, boolean allowNullValues) {
		super(name, cache, allowNullValues);
	}

	@Override
	public <T> T get(Object key, Callable<T> valueLoader) {
		boolean[] loaded = {false};
		T value = super.get(key, () -> {
			loaded[0] = true;
			log.debug("Cache miss: {}[{}]", getName(), key);
			return valueLoader.call();
		});
		if (!loaded[0]) {
			log.debug("Cache hit: {}[{}]", getName(), key);
		}
		return value;
	}

}
