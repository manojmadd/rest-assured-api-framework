# Architecture

The framework is a layered Service Object design: the API equivalent of page objects.
A test never writes a URL, a header or a raw JSON string; it calls a client, gets a
`Response`, and decides what to assert.

```
tests ──► clients ──► SpecFactory ──► REST Assured 7 ──► Toolshop API
  │          │             │
  │          │             └── ReportingFilter: every exchange → log + ApiCallLog (per thread)
  │          └── one class per resource, one method per endpoint, returns Response
  ├── models: Java records for every request/response shape (snake_case via Jackson)
  ├── data: builders (UserBuilder, InvoiceBuilder, PaymentDetails), AddressResolver, JsonData
  ├── auth: TokenService (cached 5-minute JWTs), Credentials
  ├── reporting: Extent report, TestNG listeners, RetryAnalyzer
  └── mock: PaymentGatewayMock (WireMock) for the failure modes the live API cannot show
```

## Layers

| Package | Responsibility | Rule |
|---|---|---|
| `config` | `-Denv`, `-Dtarget`, properties files | read system properties here only |
| `specs` | base request/response specs, timeouts, Jackson mapper, reporting filter | the only place that imports `RestAssured` directly |
| `clients` | service objects | no assertions, no test data, return `Response` |
| `models` | records matching the OpenAPI schemas | no logic, snake_case handled by the mapper |
| `data` | valid-by-default builders, data loaders, address resolution | a test changes only the field it is about |
| `auth` | tokens and credentials | never retry a failed login (lockout) |
| `reporting` | Extent, listeners, retry | tests do not know about Extent |
| `mock` | WireMock gateway stand-in | magic card numbers select behaviour |
| `tests` (test scope) | TestNG classes per resource | groups decide the suite, not packages |
| `bdd` (test scope) | Cucumber steps and runner | steps call the same clients |
| `karate` (test scope + resources) | five Karate scenarios | run through Karate's Runner inside TestNG |

## Three layers, one implementation

* **TestNG** is the main layer: fast, parallel at method level, data providers for matrices.
* **Cucumber** adds business-readable scenarios for the flows a product owner cares about
  (register, pay with each method, address refusal). Steps reuse clients and builders.
* **Karate** is a deliberately small sample (status, products shape, search, 404, cart) to show
  the schema-by-example style; it runs from a TestNG test via `Runner.path(...)`.

## Run-time switches

| Switch | Values | Default | Effect |
|---|---|---|---|
| `-Dsuite` | smoke, regression, payments, contract, mock, bdd, karate | smoke | which `suites/*.xml` Surefire runs |
| `-Denv` | dev, qa, prod | qa | which `config/*.properties` is loaded |
| `-Dtarget` | main, with-bugs | main | which API build; base URL overridable per env |
| `-Dretry` | 0, 1, 2 | 0 | retries per failed test (CI uses 1) |
| `-Dcucumber.filter.tags` | any tag expression | all | BDD scenario filter |
| `-Dmock.port` | port | 8089 | WireMock gateway port |

## Reporting

`ReportingFilter` records method, URL, status and time for every call. On failure the TestNG
listener writes the last five exchanges (request headers with the token masked, request body,
response body) into the Extent test, so a failed CI run is diagnosable from the HTML report
alone. Log4j writes the same lines to `logs/framework.log`.

## Parallelism

Suites run `parallel="methods"`; every piece of state is either thread-local (`ApiCallLog`,
Extent test) or immutable. Tests that need an account register their own, so no two threads
ever share a mutable user. Tokens are cached per email and refreshed after three minutes
(the API issues five-minute JWTs).
