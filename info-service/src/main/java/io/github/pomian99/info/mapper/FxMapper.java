package io.github.pomian99.info.mapper;

import io.github.pomian99.info.client.dto.FrankfurterRates;
import io.github.pomian99.info.dto.FxResponse;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper
public interface FxMapper {

	@Mapping(target = "localCurrency", source = "base")
	@Mapping(target = "source", constant = "Frankfurter")
	FxResponse toResponse(FrankfurterRates rates);

}
