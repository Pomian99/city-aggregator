# City Info Aggregator

Four Spring Boot microservices that answer one question: *what is worth knowing about this
city right now?* One public endpoint takes a city name and returns its coordinates, the
current weather with a 24-hour forecast, nearby places described by Wikipedia and the
exchange rates of the local currency. The data comes from four public APIs, none of which
needs a key.

When a source fails, the answer still comes, without that section: `206 Partial Content`
with `meta.degraded=true`.

- [Running](#running)
- [Architecture](#architecture)
- [Example requests](#example-requests)
- [External APIs](#external-apis)
- [Resilience](#resilience)
- [Observability](#observability)
- [API documentation](#api-documentation)
- [Known limitations](#known-limitations)

## Running

You need Docker. From the repository root:

```bash
docker compose up --build -d --wait
curl http://localhost:8080/api/cities/Krakow
```

The first build downloads the Maven dependencies and takes a few minutes; a rebuild without
changes takes seconds. `--wait` returns once all four containers are healthy. Only the
gateway is published, at port 8080. The other services are reachable only inside the compose
network.

Stop everything with `docker compose down`.

On Windows PowerShell 5.1 `curl` is a different command (`Invoke-WebRequest`); use
`curl.exe` instead, with the same arguments.

### Without Docker

You need Java 21. Start each service in its own terminal (the gateway last); they listen on
ports 8080-8083 and the gateway finds the others at `localhost`:

```bash
./mvnw -pl city-service spring-boot:run
./mvnw -pl weather-service spring-boot:run
./mvnw -pl info-service spring-boot:run
./mvnw -pl gateway-service spring-boot:run
```

### Tests

```bash
./mvnw verify
```

Neither Docker nor internet access is needed: WireMock stands in for the external APIs in the
services' tests and for the internal services in the gateway's tests.

## Architecture

| Service | Port | Responsibility | External API |
|---|---|---|---|
| `gateway-service` | 8080, public | The only entry point. Calls the other services, aggregates their answers, degrades to a partial response when one fails | - |
| `city-service` | 8081 | Turns a city name in any language into a standard name, country code and coordinates | Nominatim |
| `weather-service` | 8082 | Current weather and the forecast for the next 24 hours for coordinates | Open-Meteo |
| `info-service` | 8083 | Places near coordinates with a short description, link and picture; exchange rates of a country's currency | Wikipedia, Frankfurter |

![Components](docs/architecture.png)

How one request flows:

1. The gateway asks `city-service` for the city. Without it there is nothing to aggregate, so
   an unknown city ends with `404` and a failure of `city-service` with `503`.
2. With the coordinates and the country code, the gateway asks for the weather, the
   attractions and the exchange rates **in parallel** (virtual threads), each call behind its
   own circuit breaker.
3. A section whose call fails, takes longer than 8 seconds or has an open circuit is left
   out: the answer is `206` and `meta.unavailable` names the missing sections.

![One request](docs/request-flow.png)

The diagrams are drawn from [`docs/architecture.puml`](docs/architecture.puml) and
[`docs/request-flow.puml`](docs/request-flow.puml). After changing a `.puml` file, export it
again as PNG, e.g. with the PlantUML Integration plugin in IntelliJ.

Each service owns its external API: only `city-service` knows Nominatim, so a change in
Nominatim's format touches one service. The services share no code; each keeps its own DTOs
for the data it reads, so they can change independently.

Internal contracts:

| Endpoint | Answer |
|---|---|
| `GET /internal/city?query={name}` | `{name, country, lat, lon}` |
| `GET /internal/weather?lat={lat}&lon={lon}&units=metric` | `{temp, feelsLike, condition, forecastHours[]}` |
| `GET /internal/info?lat={lat}&lon={lon}&lang=pl&limit=3` | `[{title, snippet, url, imageUrl}]` |
| `GET /internal/fx?country={code}` | `{localCurrency, rates, date, source}` |

Errors in every service are [RFC 9457](https://www.rfc-editor.org/rfc/rfc9457) problem
details (`application/problem+json`).

## Example requests

The answers below were recorded from the running system; long texts are shortened with `...`.

### Full answer: 200

`GET /api/cities/{city}` takes two optional parameters: `lang` (Wikipedia language code,
default `pl`) and `units` (`metric` or `imperial`, default `metric`).

```bash
curl -i http://localhost:8080/api/cities/Krak%C3%B3w
```

```http
HTTP/1.1 200
X-Request-Id: 57745bd2
Content-Type: application/json
```

```json
{
  "city": {"name": "Kraków", "country": "PL", "lat": 50.0619474, "lon": 19.9368564},
  "weather": {
    "temp": 5.8,
    "feelsLike": 3.6,
    "condition": "DRIZZLE",
    "forecastHours": [
      {"t": "2026-12-22T16:00:00Z", "temp": 5.9},
      {"t": "2026-12-22T17:00:00Z", "temp": 5.4},
      "... 24 hours in total"
    ]
  },
  "info": [
    {
      "title": "Sukiennice w Krakowie",
      "snippet": "Sukiennice – zabytkowy budynek sukiennic znajdujący się w Krakowie na Starym Mieście, pośrodku Rynku Głównego.",
      "url": "https://pl.wikipedia.org/wiki/Sukiennice_w_Krakowie",
      "imageUrl": "https://thumb.wikimedia.org/wikipedia/commons/thumb/0/07/20190218_075039_TL.jpg/500px-20190218_075039_TL.jpg?..."
    },
    "... 3 places in total"
  ],
  "fx": {"localCurrency": "PLN", "rates": {"EUR": 0.22554, "USD": 0.2411}, "date": "2026-12-22", "source": "Frankfurter"},
  "meta": {
    "requestedAt": "2026-12-22T16:22:12.219607512Z",
    "sources": ["Nominatim", "Open-Meteo", "Wikipedia", "Frankfurter"],
    "degraded": false,
    "unavailable": []
  }
}
```

The same city again answers in about 50 ms instead of about 3 s, because every service has
its external API's answer in the cache.

### Other language and units

The city name may be in any language; the answer uses the English name. Rates are given
against PLN, EUR and USD, without the local currency itself.

```bash
curl "http://localhost:8080/api/cities/Praha?lang=en&units=imperial"
```

```json
{
  "city": {"name": "Prague", "country": "CZ", "lat": 50.0874654, "lon": 14.4212535},
  "weather": {"temp": 37.3, "feelsLike": 32.9, "condition": "CLOUDY", "forecastHours": ["..."]},
  "info": [
    {"title": "Prague", "snippet": "Prague ... is the capital and largest city of the Czech Republic ...", "url": "https://en.wikipedia.org/wiki/Prague", "imageUrl": "..."},
    "..."
  ],
  "fx": {"localCurrency": "CZK", "rates": {"EUR": 0.040925, "PLN": 0.18145, "USD": 0.043749}, "date": "2026-12-22", "source": "Frankfurter"},
  "meta": {"requestedAt": "...", "sources": ["Nominatim", "Open-Meteo", "Wikipedia", "Frankfurter"], "degraded": false, "unavailable": []}
}
```

### A service is down: 206

Stop the weather service and ask again:

```bash
docker compose stop weather-service
curl -i http://localhost:8080/api/cities/Krak%C3%B3w
```

```http
HTTP/1.1 206
Content-Type: application/json
```

```json
{
  "city": {"name": "Kraków", "country": "PL", "lat": 50.0619474, "lon": 19.9368564},
  "weather": null,
  "info": ["... as before"],
  "fx": {"localCurrency": "PLN", "rates": {"EUR": 0.22554, "USD": 0.2411}, "date": "2026-12-22", "source": "Frankfurter"},
  "meta": {
    "requestedAt": "2026-12-22T16:22:23.994997524Z",
    "sources": ["Nominatim", "Wikipedia", "Frankfurter"],
    "degraded": true,
    "unavailable": ["weather"]
  }
}
```

The first requests wait for the connection timeout (about 2.2 s). After a few failures the
`weather` circuit breaker opens and the gateway stops calling the weather service: the next
answers take about 20 ms. You can watch it in the gateway's log
(`Circuit breaker weather: State transition from CLOSED to OPEN`) and in
`/actuator/circuitbreakers`. Thirty seconds later the circuit lets two test calls through;
`docker compose start weather-service` brings the full answers back.

A country whose currency Frankfurter does not know is not a degradation: `fx` is `null`, the
answer stays `200`.

### Errors

Unknown city: 404.

```bash
curl -i http://localhost:8080/api/cities/Qwxzyvb
```

```http
HTTP/1.1 404
Content-Type: application/problem+json

{"detail":"City not found: Qwxzyvb","status":404,"title":"Not Found"}
```

Wrong parameter: 400.

```bash
curl -i "http://localhost:8080/api/cities/Krakow?units=kelvin"
```

```http
HTTP/1.1 400
Content-Type: application/problem+json

{"detail":"Validation failure","status":400,"title":"Bad Request"}
```

When `city-service` itself is down, the answer is `503` with a problem detail.

### Request id

Every answer carries an `X-Request-Id` header. Send your own and find the request in the logs
of all four services:

```bash
curl -s -o /dev/null -H "X-Request-Id: demo-1" http://localhost:8080/api/cities/Krak%C3%B3w
docker compose logs | grep demo-1
```

```text
city-service-1     | ... INFO ... [demo-1] i.g.p.city.config.RequestIdFilter        : GET /internal/city?query=Krak%C3%B3w -> 200 (503 ms)
weather-service-1  | ... INFO ... [demo-1] i.g.p.weather.config.RequestIdFilter     : GET /internal/weather?lat=50.0619474&lon=19.9368564&units=metric -> 200 (...)
info-service-1     | ... INFO ... [demo-1] i.g.p.info.config.RequestIdFilter        : GET /internal/fx?country=PL -> 200 (565 ms)
info-service-1     | ... INFO ... [demo-1] i.g.p.info.config.RequestIdFilter        : GET /internal/info?lat=50.0619474&lon=19.9368564&lang=pl&limit=3 -> 200 (...)
gateway-service-1  | ... INFO ... [demo-1] i.g.p.g.service.CityAggregatorService    : Full response for Kraków (PL) from [Nominatim, Open-Meteo, Wikipedia, Frankfurter]
gateway-service-1  | ... INFO ... [demo-1] i.g.p.gateway.config.RequestIdFilter     : GET /api/cities/Krak%C3%B3w -> 200 (2877 ms)
```

An id with characters other than letters, digits and `-`, or longer than 64 characters, is
replaced with a generated one, so a client cannot forge log lines.

## External APIs

None of them needs a key or an account.

| API | Used by | What for | Limits and how we keep them |
|---|---|---|---|
| [Nominatim](https://nominatim.org/release-docs/latest/api/Search/) (OpenStreetMap) | `city-service` | City name → name, country, coordinates | The [usage policy](https://operations.osmfoundation.org/policies/nominatim/) allows at most 1 request per second and requires an identifying `User-Agent`. A rate limiter keeps us at 1 request/s; found cities are cached for 24 h |
| [Open-Meteo](https://open-meteo.com/en/docs) | `weather-service` | Current weather and hourly forecast | Free for non-commercial use, 10 000 requests a day. Forecasts are cached for 10 min |
| [Wikipedia GeoSearch](https://www.mediawiki.org/wiki/Extension:GeoData#list=geosearch) | `info-service` | Articles about places within 10 km, with a description and a picture | Asks for an identifying `User-Agent`. Results are cached for 24 h |
| [Frankfurter](https://frankfurter.dev/) | `info-service` | Exchange rates (European Central Bank data, updated once a working day) | No published limit. Rates are cached for 1 h |

The `User-Agent` sent to Nominatim and Wikipedia is `city-info-demo/0.1`, set in
`spring.cloud.openfeign.client.config.<client>.default-request-headers.User-Agent` in the
`application.properties` of `city-service` and `info-service`. Anyone running the system for
more than a demo should put their own contact there (e.g. `my-app/1.0 (me@example.com)`), as
both policies ask.

## Resilience

| Mechanism | Where | Configuration |
|---|---|---|
| Circuit breaker | gateway, one per section: `city`, `weather`, `info`, `fx` | Opens when at least half of the last 10 calls failed (counted from 5 calls); stays open 30 s, then lets 2 test calls through. A `404` or `400` is an answer, not a failure |
| Time limiter | gateway | 8 s per call |
| Partial response | gateway | A failed `weather`, `info` or `fx` section becomes `null`, the answer `206` with `meta.degraded=true` |
| Retry with exponential backoff | city, weather, info, around each external API call | 3 attempts, waiting 300 ms and then 600 ms. Retried: timeouts, connection errors, `429`, `500`, `502`, `503`, `504`, and Wikipedia's errors reported in a `200` body (e.g. `maxlag`). After the last attempt the service answers `502` |
| Rate limiter | city-service, Nominatim | 1 request per second. A request over the limit waits up to 1 s for its turn, then gets `503` |
| Cache (Caffeine) | city, weather, info | cities 24 h, forecasts 10 min, attractions 24 h, rates 1 h. Concurrent requests for the same key make one external call |
| Timeouts | all Feign clients | connect 2 s; read 2 s in the services, 8 s in the gateway (it waits for the services' retries) |

The settings live in each service's `application.properties`, next to comments explaining the
numbers.

## Observability

### Logs

Every log line carries the request id in brackets after the thread name (see
[Request id](#request-id)). At `INFO` each service logs one line per request (method, path,
status, time; health checks are skipped) and the gateway logs whether the answer was full or
partial. `WARN` marks a degradation: a retry, a fallback, a partial answer, a circuit breaker
changing state. `ERROR` marks a failure after the last retry or an unexpected exception.

Cache hits and misses and the time of every external API call are logged at `DEBUG`. To see
them:

- in `application.properties`: uncomment `logging.level.io.github.pomian99.<service>=DEBUG`;
- in Docker, without a rebuild: add `LOGGING_LEVEL_IO_GITHUB_POMIAN99_CITY: DEBUG` to the
  service's `environment` in `docker-compose.yml` and run `docker compose up -d city-service`;
- at runtime, without a restart, through the `loggers` endpoint:

  ```bash
  docker compose exec city-service curl -s -X POST localhost:8081/actuator/loggers/io.github.pomian99.city \
    -H "Content-Type: application/json" -d '{"configuredLevel":"DEBUG"}'
  ```

  `{"configuredLevel":null}` restores the previous level.

### Actuator

| Endpoint | Services | What it shows |
|---|---|---|
| `/actuator/health`, `/actuator/health/liveness`, `/actuator/health/readiness` | all | Whether the service is alive and ready; Docker's health checks use `readiness` |
| `/actuator/metrics` | all | JVM and HTTP metrics, plus `resilience4j.*` and `cache.*` (e.g. `cache.gets` with `result=hit` or `miss`) |
| `/actuator/loggers` | all | Log levels, changeable at runtime |
| `/actuator/circuitbreakers`, `/actuator/circuitbreakerevents` | gateway | State and recent events of every circuit breaker |
| `/actuator/caches` | city, weather, info | The caches and their names |
| `/actuator/retries`, `/actuator/retryevents` | city, weather, info | Retry instances and recent retries |
| `/actuator/ratelimiters` | city | The Nominatim rate limiter |

The gateway's endpoints are at `http://localhost:8080/actuator/...`. The other services are
not published, so ask them from inside their container:

```bash
docker compose exec city-service curl -s localhost:8081/actuator/metrics/cache.gets
```

## API documentation

springdoc generates the OpenAPI description from the code. While a service is running:

- `/v3/api-docs` (JSON) and `/v3/api-docs.yaml` (YAML),
- `/swagger-ui.html`, a page to read and try the API: for the gateway
  `http://localhost:8080/swagger-ui.html`.

The internal services are not published in Docker; their pages are available when they run
locally (ports 8081-8083).

Exported copies of all four descriptions are in [`docs/openapi/`](docs/openapi), as JSON and
YAML. After changing an endpoint, export them again with the system running in Docker:

```bash
for p in gateway-service:8080 city-service:8081 weather-service:8082 info-service:8083; do
  s=${p%%:*}; port=${p##*:}
  docker compose exec -T $s curl -fs localhost:$port/v3/api-docs.yaml > docs/openapi/$s.yaml
  docker compose exec -T $s curl -fs localhost:$port/v3/api-docs | python -m json.tool --indent 2 --no-ensure-ascii > docs/openapi/$s.json
done
```

The description says what the API *declares*; the integration tests check what it *does*.

## Known limitations

- **Cache and rate limiter are in memory, per instance.** A restart empties the caches, and two
  instances of `city-service` would each allow 1 request per second to Nominatim. More
  instances would need a shared cache and limiter (e.g. Redis).
- **No distributed tracing or Prometheus endpoint.** The request id in the logs ties a
  request together across services, and the metrics are available through
  `/actuator/metrics`, but there are no spans with timings (Micrometer Tracing + Zipkin) and no
  scrape endpoint for Prometheus.
- **Nominatim's limit can fail a request.** When requests for new cities come faster than one
  per second, `city-service` answers `503` and the gateway passes it on, since without the city
  there is no answer. Cities already in the cache are not affected. These `503`s also count as
  failures for the gateway's `city` circuit breaker.
- **"Attractions" are articles near the point.** Wikipedia GeoSearch returns any article
  with coordinates within 10 km, closest first, so next to landmarks it can return e.g. a
  sports event held in the city.
- **Exchange rates only for the currencies of the European Central Bank** (about 30).
  Elsewhere `fx` is `null`.
- **Feign's default HTTP client repeats a GET once by itself** after a dropped connection,
  before our retry sees the failure, so an external API can receive up to 6 requests instead
  of 3 in that case.
- **The internal services have no authentication.** They are protected only by not being
  published outside the Docker network.
