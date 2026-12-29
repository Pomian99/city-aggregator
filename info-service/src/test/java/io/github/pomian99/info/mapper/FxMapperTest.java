package io.github.pomian99.info.mapper;

import io.github.pomian99.info.client.dto.FrankfurterRates;
import io.github.pomian99.info.dto.FxResponse;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class FxMapperTest {

	private final FxMapper mapper = new FxMapperImpl();

	@Test
	void mapsRatesToResponse() {
		Map<String, BigDecimal> rates = Map.of("EUR", new BigDecimal("0.22531"), "USD", new BigDecimal("0.24117"));
		FrankfurterRates source = new FrankfurterRates("PLN", LocalDate.of(2026, 12, 18), rates);

		assertThat(mapper.toResponse(source))
				.isEqualTo(new FxResponse("PLN", rates, LocalDate.of(2026, 12, 18), "Frankfurter"));
	}

}
