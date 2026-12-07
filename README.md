# Flight Aggregator

A Spring Boot service that searches several flight suppliers at once and returns one list of flights, cheapest first. It currently aggregates **CrazyAir** and **ToughJet**, and is built so that adding a supplier means adding one adapter.

Kotlin 2.0, Spring Boot 3.1, JDK 21.

## Running

```bash
./gradlew test       # unit, slice and WireMock integration tests
```

To run the service locally against stub suppliers, use two terminals:

```bash
./gradlew wiremock   # stub CrazyAir and ToughJet APIs on http://localhost:8089
./gradlew bootRun    # the API on http://localhost:8080
```

Then send the example request under [API](#api). The stubs live in `local/wiremock/mappings` and return the same flights for any search.

Configuration lives in `src/main/resources/application.properties`. The defaults point at the stubs:

| Property | Default | Meaning |
| --- | --- | --- |
| `suppliers.crazy-air.url` | `http://localhost:8089/crazy-air` | CrazyAir base URL |
| `suppliers.tough-jet.url` | `http://localhost:8089/tough-jet` | ToughJet base URL |
| `suppliers.timeout` | `3s` | connect and read timeout for every supplier call |

Override any of them on the command line (`./gradlew bootRun --args='--suppliers.crazy-air.url=https://...'`) or with environment variables such as `SUPPLIERS_CRAZYAIR_URL`. To see how the service handles failing suppliers:

| Scenario | `bootRun --args` | Result |
| --- | --- | --- |
| ToughJet down | `--suppliers.tough-jet.url=http://localhost:9999` | `200` with CrazyAir's flights only |
| ToughJet slow | `--suppliers.tough-jet.url=http://localhost:8089/slow --suppliers.timeout=1s` | `200` with CrazyAir's flights after about 1s |
| Every supplier down | both URLs set to `http://localhost:9999` | `503` |

## API

### `GET /flights`

| Parameter | Format | Rules |
| --- | --- | --- |
| `origin` | 3 letter IATA code, e.g. `LHR` | required, upper case |
| `destination` | 3 letter IATA code, e.g. `AMS` | required, upper case |
| `departureDate` | `ISO_LOCAL_DATE`, e.g. `2030-01-10` | required |
| `returnDate` | `ISO_LOCAL_DATE` | required, not before `departureDate` |
| `numberOfPassengers` | integer | required, 1 to 4 |

```bash
curl 'localhost:8080/flights?origin=LHR&destination=AMS&departureDate=2030-01-10&returnDate=2030-01-17&numberOfPassengers=2'
```

```json
[
  {
    "airline": "KLM",
    "supplier": "CrazyAir",
    "fare": 100.00,
    "departureAirportCode": "LHR",
    "destinationAirportCode": "AMS",
    "departureDate": "2030-01-10T06:00:00",
    "arrivalDate": "2030-01-10T08:20:00"
  },
  {
    "airline": "easyJet",
    "supplier": "ToughJet",
    "fare": 145.50,
    "departureAirportCode": "LHR",
    "destinationAirportCode": "AMS",
    "departureDate": "2030-01-10T12:00:00",
    "arrivalDate": "2030-01-10T14:10:00"
  },
  {
    "airline": "British Airways",
    "supplier": "CrazyAir",
    "fare": 210.50,
    "departureAirportCode": "LHR",
    "destinationAirportCode": "AMS",
    "departureDate": "2030-01-10T09:00:00",
    "arrivalDate": "2030-01-10T11:15:00"
  }
]
```

Flights are ordered by `fare`, the total price rounded to 2 decimals. Dates use `ISO_DATE_TIME`.

### Errors

Search errors are returned as [RFC 7807](https://www.rfc-editor.org/rfc/rfc7807) problem details (`application/problem+json`).

| Status | When |
| --- | --- |
| `400` | a parameter is missing or invalid; `errors` maps each rejected parameter to its problem, and the date-order check is reported as `returnOnOrAfterDeparture` |
| `503` | every supplier failed or timed out |

```json
{
  "type": "about:blank",
  "title": "Bad Request",
  "status": 400,
  "detail": "Invalid flight search request",
  "instance": "/flights",
  "errors": {
    "origin": "must be a 3 letter IATA code",
    "numberOfPassengers": "must be less than or equal to 4"
  }
}
```

If only some suppliers fail, the search still returns `200` with the flights from the others, and the failures are logged.

## Architecture

The code follows a hexagonal (ports and adapters) layout under `org.deblock.exercise`:

```mermaid
flowchart TB
    client(["API client"])

    subgraph web["adapter.web · inbound adapter"]
        direction LR
        controller["FlightSearchController<br/>GET /flights"]
        request["FlightSearchRequest<br/>validation"]
        response["FlightResponse<br/>fare to 2 dp"]
        advice["ApiExceptionHandler<br/>problem details"]
        controller ~~~ request ~~~ response ~~~ advice
    end

    subgraph app["application · core"]
        direction LR
        service["FlightSearchService<br/>parallel fan-out on virtual threads,<br/>sort by fare, skip failed suppliers"]
    end

    config["config.SupplierConfig<br/>virtual-thread executor"]

    subgraph domain["domain · core, no Spring"]
        direction LR
        model["FlightSearch, Flight<br/>SuppliersUnavailableException"]
        port{{"port.FlightSupplier<br/>outbound port"}}
        model ~~~ port
    end

    subgraph supplier["adapter.supplier · outbound adapters"]
        direction LR
        crazy["crazyair<br/>CrazyAirClient + CrazyAirFlight"]
        factory["SupplierRestTemplateFactory<br/>base URL + shared timeout"]
        tough["toughjet<br/>ToughJetClient + ToughJetFlight"]
        crazy --- factory --- tough
    end

    subgraph external["supplier APIs"]
        direction LR
        crazyApi(["CrazyAir API"])
        toughApi(["ToughJet API"])
        crazyApi ~~~ toughApi
    end

    client -- "HTTP" --> web
    web -- "calls" --> app
    config -. "executor" .-> app
    app -- "uses" --> domain
    domain -. "FlightSupplier implemented by" .-> supplier
    supplier -- "HTTP" --> external

    classDef coreNode fill:#e8f1ff,stroke:#3b6fd8
    classDef adapterNode fill:#fff4e0,stroke:#d08a1e
    classDef externalNode fill:#f2f2f2,stroke:#888
    classDef coreLayer fill:#f3f8ff,stroke:#3b6fd8
    classDef adapterLayer fill:#fffaf0,stroke:#d08a1e
    classDef externalLayer fill:#fafafa,stroke:#888
    class service,model,port coreNode
    class controller,request,response,advice,crazy,tough,factory adapterNode
    class client,crazyApi,toughApi externalNode
    class app,domain coreLayer
    class web,supplier adapterLayer
    class external externalLayer
```

- **`domain`** holds the model (`FlightSearch`, `Flight`) and the `FlightSupplier` port. It has no Spring or adapter imports.
- **`application`** holds `FlightSearchService`, which calls every `FlightSupplier` bean in parallel, one virtual thread each, then merges the results and sorts them by fare.
- **`adapter.web`** turns HTTP requests into a `FlightSearch`, validates them, and maps errors to problem details.
- **`adapter.supplier`** has one package per supplier. Each translates the search into that supplier's request format and its response back into `Flight`.
- **`config`** provides the virtual-thread executor the service runs supplier calls on.

### Adding a supplier

1. Create a package under `adapter.supplier` with a `@Component` that implements `FlightSupplier`.
2. Build its `RestTemplate` with `SupplierRestTemplateFactory`, so it gets the shared timeout.
3. Map the supplier's response to `Flight`, and add its URL to `application.properties`.

Spring injects every `FlightSupplier` into `FlightSearchService`, so nothing else changes.

## Suppliers

Both suppliers are called with `GET {baseUrl}/flights` and return a JSON array.

| | CrazyAir | ToughJet |
| --- | --- | --- |
| Query parameters | `origin`, `destination`, `departureDate`, `returnDate`, `passengerCount` | `from`, `to`, `outboundDate`, `inboundDate`, `numberOfAdults` |
| Fare | `price` | `basePrice * (1 - discount / 100) + tax` |
| Airline and airports | `airline`, `departureAirportCode`, `destinationAirportCode` | `carrier`, `departureAirportName`, `arrivalAirportName` (IATA codes despite the names) |
| Times | local date-times, passed through | instants, converted to UTC |

Assumptions, where the supplier APIs leave room for interpretation:

- Prices are the total for the whole party. CrazyAir documents `price` as the total price, and ToughJet is assumed to match.
- ToughJet's discount applies to the base price only; tax is added on top without discount.
- CrazyAir's times are presumably airport-local. Aligning them with ToughJet's UTC times would need airport time-zone data.
- CrazyAir's `cabinclass` has no field in `Flight`, so it is ignored.

## Testing

- **`FlightSearchServiceTest`**: merging and ordering, partial and total supplier failure, and that suppliers are called in parallel.
- **`CrazyAirClientTest`, `ToughJetClientTest`**: request parameters, response mapping and fare calculation, against Spring's `MockRestServiceServer`.
- **`FlightSearchControllerTest`**: every validation rule, the error format and the `503` path, with `@WebMvcTest`.
- **`FlightSearchIntegrationTest`**: the full application against WireMock, covering the happy path and a supplier that times out.

## Known limitations

### Supplier timeouts limit each read, not the whole call

Each supplier client sets two timeouts from `suppliers.timeout` (3s by default) in `SupplierRestTemplateFactory`:

- Connect timeout: the longest we wait to open the connection.
- Read timeout: the longest we wait between two pieces of data. It is not a limit on the whole response.

So the clock restarts every time some data arrives:

```
Supplier is dead or hangs:         [connect]......3s, no data → timeout ✅
Supplier sends 1 byte every 2s:    [connect] b..b..b..b..b..b..  → never times out ❌
```

The second supplier never goes 3s without sending something, so the read timeout never fires. The full response could take minutes, and because `FlightSearchService` waits for every supplier, the whole search waits with it. A hard deadline per supplier (`CompletableFuture.completeOnTimeout`) would bound the total time.

### Partial results are not flagged

A partial result looks the same as a complete one to the client. Failed suppliers are only visible in the logs.
