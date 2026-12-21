package io.github.pomian99.gateway.controller;

final class StubResponses {

	static final String CITY = """
			{"name": "Kraków", "country": "PL", "lat": 50.06, "lon": 19.94}
			""";

	static final String WEATHER = """
			{"temp": 8.4, "feelsLike": 7.2, "condition": "DRIZZLE",
			 "forecastHours": [{"t": "2026-12-21T08:00:00Z", "temp": 8.5}]}
			""";

	static final String INFO = """
			[{"title": "Sukiennice w Krakowie", "snippet": "Zabytkowy budynek.",
			  "url": "https://pl.wikipedia.org/wiki/Sukiennice_w_Krakowie", "imageUrl": null}]
			""";

	static final String FX = """
			{"localCurrency": "PLN", "rates": {"EUR": 0.22531, "USD": 0.24117}, "date": "2026-12-18", "source": "Frankfurter"}
			""";

	private StubResponses() {
	}

}
