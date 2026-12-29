package io.github.pomian99.gateway.dto;

import io.github.pomian99.gateway.client.dto.AttractionDto;
import io.github.pomian99.gateway.client.dto.CityDto;
import io.github.pomian99.gateway.client.dto.FxDto;
import io.github.pomian99.gateway.client.dto.WeatherDto;

import java.util.List;

public record CityAggregateResponse(CityDto city, WeatherDto weather, List<AttractionDto> info, FxDto fx, Meta meta) {
}
