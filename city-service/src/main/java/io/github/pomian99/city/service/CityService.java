package io.github.pomian99.city.service;

import io.github.pomian99.city.client.ExternalApiCaller;
import io.github.pomian99.city.client.NominatimClient;
import io.github.pomian99.city.client.dto.NominatimPlace;
import io.github.pomian99.city.config.CacheConfig;
import io.github.pomian99.city.dto.CityResponse;
import io.github.pomian99.city.exception.CityNotFoundException;
import io.github.pomian99.city.mapper.CityMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class CityService {

	private final NominatimClient nominatimClient;
	private final CityMapper cityMapper;
	private final ExternalApiCaller externalApiCaller;

	// "Krakow" and " krakow " are one entry. sync: concurrent requests for the same city wait
	// for one call to Nominatim instead of each making their own.
	@Cacheable(cacheNames = CacheConfig.CITIES, key = "#query.strip().toLowerCase(T(java.util.Locale).ROOT)", sync = true)
	public CityResponse findCity(String query) {
		List<NominatimPlace> city = externalApiCaller.call("nominatim", () -> nominatimClient.search(query.strip()));
		if (city.isEmpty()) {
			throw new CityNotFoundException(query);
		}
		return cityMapper.toResponse(city.getFirst());
	}

}
