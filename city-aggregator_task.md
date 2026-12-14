# Zadanie: **City Info Aggregator (mikroserwisowy agregator danych miejskich)**

## Cel

Zaprojektuj i zaimplementuj zestaw mikroserwisów, które po podaniu nazwy miasta zwrócą skonsolidowane informacje z **co najmniej jednego publicznego API** (docelowo 2–3), np. pogodę, ciekawostki, zdjęcia/atrakcje oraz kursy walut dla lokalnej waluty. System ma udostępnić **pojedynczy publiczny endpoint**.
---

## Architektura (wymagana)

* **gateway-service** 

  * Jedyny publiczny punkt wejścia: `GET /api/cities/{city}`
  * Odpowiada agregatem z pozostałych serwisów.

* **city-service** 
  * Normalizuje i weryfikuje nazwę miasta (np. transliteracja, fuzzy search).
  * Zwraca ustandaryzowane dane bazowe o mieście: nazwa, kraj, współrzędne.

* **weather-service**

  * Pobiera bieżącą pogodę (i/lub prognozę 24h) dla współrzędnych.

* **info-service**

  * Pobiera 2–3 ciekawostki/opisy/atrakcje o mieście (krótki tekst + link/zdjęcie).

  * Zwraca kurs lokalnej waluty względem PLN.

> Wszystkie serwisy: Spring Boot 4.x, Java 17+, Gradle/Maven, Actuator.
> Komunikacja synchroniczna (HTTP)

---

## Publiczne API (wybór przynajmniej jednego; rekomendacja: 2–3)

* **Pogoda:** OpenWeatherMap / Meteo / WeatherAPI (free tier).
* **Informacje/atrakcje:** Wikipedia REST/GeoSearch, Wikidata, OpenTripMap, TheCatAPI (dla zabawnego „zdjęcia dnia”).
* **Waluty:** Frankfurter.app, ExchangeRate.host.
* **Geolokalizacja:** Nominatim (OpenStreetMap) lub GeoDB Cities.

---

## Kontrakty API

### Wejście (Gateway)

`GET /api/cities/{city}?lang=pl&units=metric`

### Wyjście (Gateway – przykład)

```json
{
  "city": {
    "name": "Kraków",
    "country": "PL",
    "lat": 50.0614,
    "lon": 19.9383
  },
  "weather": {
    "temp": 18.4,
    "feelsLike": 17.9,
    "condition": "Cloudy",
    "forecastHours": [
      {"t": "2025-09-23T12:00Z", "temp": 19.2}
    ]
  },
  "info": [
    {"title": "Rynek Główny", "snippet": "Największy średniowieczny rynek w Europie.", "url": "…", "imageUrl": "…"}
  ],
  "fx": {
    "localCurrency": "PLN",
    "rates": {"EUR": 0.23, "USD": 0.25},
    "source": "Frankfurter.app"
  },
  "meta": {
    "requestedAt": "2025-09-23T11:48:00Z",
    "sources": ["OpenWeather", "Wikipedia", "Frankfurter"]
  }
}
```

### Kontrakty międzyserwisowe (min.)

* `city-service`: `GET /internal/city?query={q}` → `{ name, country, lat, lon }`
* `weather-service`: `GET /internal/weather?lat={lat}&lon={lon}&units=metric`
* `info-service`: `GET /internal/info?lat={lat}&lon={lon}&lang=pl&limit=3`

---

## Wymagania niefunkcjonalne

* **Resilience:** Spring Cloud CircuitBreaker (Resilience4j) – fallback ,**partial responses** (np. gdy info-service padnie, zwracamy weather + meta z informacją o degradacji), retry.

* **Testy:**

  * Unit (JUnit5),
  * **Integracyjne** z WireMock do stubowania zewnętrznych API,

---

## Scenariusze do zaimplementowania (MVP)

1. `GET /api/cities/{city}` zwraca pełny agregat 
2. Gdy zewnętrzne API odmawia (429/5xx) – **retry z backoffem** + fallback; odpowiedź 206 Partial Content z polem `meta.degraded=true`.
4. **Health & readiness** endpointy na każdym serwisie.
5. **Dokumentacja OpenAPI** (Springdoc) na Gateway i serwisach wewnętrznych.

---

## Kryteria oceny

* **Projekt architektury (25%)** – czytelny podział odpowiedzialności, granice serwisów, diagram.
* **Jakość kodu (25%)** – testy, obsługa błędów, czystość, konfiguracja.
* **Niezawodność i obserwowalność (20%)** – circuit breakers, metryki, logi, tracing.
* **Integracja z API zewnętrznymi (20%)** – poprawne cache’owanie, ograniczenie zapytań, radzenie sobie z rate-limitami.
* **DevEx (10%)** – uruchomienie jednym `docker compose up`, README, przykładowe zapytania curl.

---

## Co dostarczyć

* Repo z modułami: `gateway-service/`, `city-service/`, `weather-service/`, `info-service/`.
* `docker-compose.yml`
* `README.md` z:

  * instrukcją uruchomienia ,
  * opisem użytych API i kluczy,
  * przykładowymi requestami i expected responses,
  * diagramem architektury (PNG/PlantUML).
* Pliki OpenAPI (JSON/YAML) dla Gateway i serwisów.

---

## Podpowiedzi implementacyjne (żeby nie utopić się w szczegółach)

* Zacznij od **szkieletu**:DTO, interfejsy klientów (`FeignClient`), „happy path”.
* Włącz **WireMock** w testach, zanim uderzysz w prawdziwe API.

---