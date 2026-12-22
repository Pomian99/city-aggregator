package io.github.pomian99.city.service;

import io.github.pomian99.city.client.ExternalApiCaller;
import io.github.pomian99.city.client.NominatimClient;
import io.github.pomian99.city.client.dto.NominatimPlace;
import io.github.pomian99.city.dto.CityResponse;
import io.github.pomian99.city.exception.CityNotFoundException;
import io.github.pomian99.city.mapper.CityMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import io.github.resilience4j.ratelimiter.RateLimiterRegistry;
import io.github.resilience4j.retry.RetryRegistry;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CityServiceTest {

	@Mock
	private NominatimClient nominatimClient;

	@Mock
	private CityMapper cityMapper;

	@Spy
	private ExternalApiCaller externalApiCaller = new ExternalApiCaller(RetryRegistry.ofDefaults(), RateLimiterRegistry.ofDefaults());

	@InjectMocks
	private CityService cityService;

	@Test
	void returnsMappedFirstResult() {
		NominatimPlace place = new NominatimPlace("Kraków", "50.06", "19.93", new NominatimPlace.Address("pl"));
		CityResponse expected = new CityResponse("Kraków", "PL", 50.06, 19.93);
		when(nominatimClient.search("Krakow")).thenReturn(List.of(place));
		when(cityMapper.toResponse(place)).thenReturn(expected);

		assertThat(cityService.findCity("Krakow")).isEqualTo(expected);
	}

	@Test
	void stripsWhitespaceBeforeSearching() {
		when(nominatimClient.search("Krakow")).thenReturn(List.of());

		assertThatThrownBy(() -> cityService.findCity("  Krakow "));
		verify(nominatimClient).search("Krakow");
	}

	@Test
	void throwsWhenNoCityFound() {
		when(nominatimClient.search("Qwxzyvb")).thenReturn(List.of());

		assertThatThrownBy(() -> cityService.findCity("Qwxzyvb"))
				.isInstanceOf(CityNotFoundException.class)
				.hasMessage("City not found: Qwxzyvb");
	}

}
