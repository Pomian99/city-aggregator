package io.github.pomian99.info.mapper;

import io.github.pomian99.info.client.dto.WikipediaResponse;
import io.github.pomian99.info.dto.Attraction;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper
public interface AttractionMapper {

	@Mapping(target = "snippet", source = "extract")
	@Mapping(target = "url", source = "fullUrl")
	@Mapping(target = "imageUrl", source = "thumbnail.source")
	Attraction toAttraction(WikipediaResponse.Page page);

}
