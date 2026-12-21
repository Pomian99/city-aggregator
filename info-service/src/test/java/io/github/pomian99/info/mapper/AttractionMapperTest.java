package io.github.pomian99.info.mapper;

import io.github.pomian99.info.client.dto.WikipediaResponse;
import io.github.pomian99.info.dto.Attraction;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class AttractionMapperTest {

	private final AttractionMapper mapper = new AttractionMapperImpl();

	@Test
	void mapsPageToAttraction() {
		WikipediaResponse.Page page = new WikipediaResponse.Page("Sukiennice w Krakowie", 0,
				"Sukiennice – zabytkowy budynek.", "https://pl.wikipedia.org/wiki/Sukiennice_w_Krakowie",
				new WikipediaResponse.Thumbnail("https://upload.wikimedia.org/sukiennice.jpg"));

		assertThat(mapper.toAttraction(page)).isEqualTo(new Attraction("Sukiennice w Krakowie",
				"Sukiennice – zabytkowy budynek.", "https://pl.wikipedia.org/wiki/Sukiennice_w_Krakowie",
				"https://upload.wikimedia.org/sukiennice.jpg"));
	}

	@Test
	void leavesImageEmptyWhenPageHasNoThumbnail() {
		WikipediaResponse.Page page = new WikipediaResponse.Page("Rynek", 0, "Opis", "https://pl.wikipedia.org/wiki/Rynek", null);

		assertThat(mapper.toAttraction(page).imageUrl()).isNull();
	}

}
