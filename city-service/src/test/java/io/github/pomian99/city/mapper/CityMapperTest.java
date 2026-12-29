package io.github.pomian99.city.mapper;

import io.github.pomian99.city.client.dto.NominatimPlace;
import io.github.pomian99.city.dto.CityResponse;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class CityMapperTest {

	private final CityMapper mapper = new CityMapperImpl();

	@Test
	void mapsNominatimPlaceToCityResponse() {
		NominatimPlace place = new NominatimPlace("Kraków", "50.0619474", "19.9368564",
				new NominatimPlace.Address("pl"));

		CityResponse response = mapper.toResponse(place);

		assertThat(response).isEqualTo(new CityResponse("Kraków", "PL", 50.0619474, 19.9368564));
	}

	@Test
	void leavesCountryEmptyWhenAddressIsMissing() {
		NominatimPlace place = new NominatimPlace("Kraków", "50.06", "19.93", null);

		assertThat(mapper.toResponse(place).country()).isNull();
	}

}
