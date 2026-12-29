package io.github.pomian99.city.mapper;

import io.github.pomian99.city.client.dto.NominatimPlace;
import io.github.pomian99.city.dto.CityResponse;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;

@Mapper
public interface CityMapper {

	@Mapping(target = "country", source = "address.countryCode", qualifiedByName = "toUpperCase")
	CityResponse toResponse(NominatimPlace place);

	@Named("toUpperCase")
	default String toUpperCase(String value) {
		return value == null ? null : value.toUpperCase();
	}

}
