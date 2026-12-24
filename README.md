# rest-assured-api-framework

[![ci](https://github.com/manojmadd/rest-assured-api-framework/actions/workflows/ci.yml/badge.svg)](https://github.com/manojmadd/rest-assured-api-framework/actions/workflows/ci.yml)
![Java 21](https://img.shields.io/badge/Java-21-blue)
![REST Assured 7](https://img.shields.io/badge/REST%20Assured-7.0-green)
![TestNG 7.13](https://img.shields.io/badge/TestNG-7.13-orange)
![Cucumber 8](https://img.shields.io/badge/Cucumber-8-brightgreen)
![Karate 1.5](https://img.shields.io/badge/Karate-1.5-purple)
![WireMock 3](https://img.shields.io/badge/WireMock-3-lightgrey)
![License MIT](https://img.shields.io/badge/license-MIT-black)

API test framework for an e-commerce REST API, built as the API-layer twin of
[selenium-java-hybrid-framework](https://github.com/manojmadd/selenium-java-hybrid-framework).
System under test: the public [Toolshop API](https://api.practicesoftwaretesting.com/api/documentation)
(OpenAPI 3, JWT auth, customer and admin roles, carts, invoices, five payment methods), plus a
WireMock stand-in for the card gateway. The `with-bugs` host is run on demand to show the suite
catching contract drift ([report](docs/reports/with-bugs-run.md)).

## What is in it

| | Count |
|---|---|
| TestNG test methods | 100 (142 executions with data providers; 5 known-gap tests excluded from the gate) |
| Cucumber scenarios | 16 in 5 features |
| Karate scenarios | 5 in 2 features |
| Service-object clients | 15, one per resource (plus the gateway) |
| Request/response records | 31 |
| JSON schemas | 11 |
| Known API gaps documented | 5 (see [docs/reports/known-gaps.md](docs/reports/known-gaps.md)) |

Suites: `smoke` (gate, ~11 tests), `regression` (everything live), `payments`, `contract`,
`mock` (WireMock gateway, offline), `bdd`, `karate`, `known-gaps` (expected to fail on the demo).

## Quick start

Needs JDK 21 on `JAVA_HOME`; Maven comes with the wrapper.

```bash
./mvnw verify -Dsuite=smoke                       # fast gate against the live API
./mvnw verify -Dsuite=regression -Dretry=1        # full live suite
./mvnw verify -Dsuite=mock                        # gateway failure modes, no internet needed
./mvnw verify -Dsuite=bdd "-Dcucumber.filter.tags=@payments"
./mvnw verify -Dsuite=karate
./mvnw verify -Dsuite=smoke -Dtarget=with-bugs    # same suite, older/defective build
```

Reports: `target/reports/extent-*.html` (every exchange of a failed test attached),
`target/reports/cucumber.html`, `target/reports/karate/`, `target/surefire-reports/`.

| Switch | Values | Default |
|---|---|---|
| `-Dsuite` | smoke, regression, payments, contract, mock, bdd, karate, known-gaps | smoke |
| `-Denv` | dev, qa, prod (config file) | qa |
| `-Dtarget` | main, with-bugs | main |
| `-Dretry` | retries per failed test | 0 |
| `-Dcucumber.filter.tags` | tag expression | all |
| `-Dapi.baseUrl` | override the host (self-hosted copy, proxy) | target default |

## Healthcare e-commerce mapping

The code uses the API's own names. This table is how each flow reads in a pharmacy /
medical-equipment shop, which is the domain the framework was designed for.

| Toolshop API | Healthcare shop | Where it is tested |
|---|---|---|
| `GET /products`, `/products/search`, filters by brand/category/price | Medicine and equipment catalogue, search by name, filter by manufacturer and price | `catalogue/ProductTests`, `karate/catalogue.feature` |
| `GET /categories/tree`, `/brands` | Therapeutic categories, manufacturers | `catalogue/BrandAndCategoryTests` |
| `POST /users/register`, `/users/login`, lockout after 3 failures, TOTP | Patient account, lockout and 2FA | `auth/*` |
| `POST /carts`, add/update/remove lines | Basket of medicines and devices | `cart/CartTests` |
| `POST /payment/check` with 5 methods | Card, bank transfer, gift card, pay-later, cash on delivery | `checkout/PaymentCheckTests` (16-row matrix) |
| `POST /invoices`, address must match postcode lookup | Order with verified delivery address | `checkout/InvoiceTests` |
| `GET /invoices/{id}`, admin status flow | Order tracking, pharmacy fulfilment | `admin/AdminTests` |
| `POST /messages` | "Ask the pharmacist" contact form | `account/ContactTests` |
| `/favorites` | Saved medicines for reorder | `account/FavoriteTests` |
| WireMock `/gateway/charge` | Card processor: decline, timeout, flaky, idempotent retry | `mock/PaymentGatewayTests` |
| `/reports/*` admin-only | Sales dashboards, 403 for patients | `admin/AdminTests` |

## Design in one minute

* **Service objects.** One client per resource, one method per endpoint, returns `Response`.
  Tests own the assertions; clients own URLs and payload shapes.
* **Records + snake_case mapper.** Every payload is a Java record; Jackson maps `first_name`
  to `firstName` once, globally (REST Assured 7 reads the mapper from the global config).
* **Valid-by-default builders.** `UserBuilder.aUser().password("weak").build()` changes one
  field; `AddressResolver` asks the API's own postcode lookup for a city the invoice rule accepts.
* **Evidence on failure.** A filter records every exchange per thread; the listener attaches the
  last five (token masked) to the Extent report.
* **Fresh users, cached tokens.** No test shares the lockable demo customer; JWTs are cached per
  account and refreshed before the 5-minute expiry.
* **Three layers, one implementation.** TestNG is the engine; Cucumber adds readable scenarios;
  Karate is a five-scenario sample. All run under one Surefire run.
* **Known gaps are tests, not deletions.** Five behaviours the demo gets wrong are kept as
  failing tests in their own suite.

More: [docs/architecture.md](docs/architecture.md), [docs/decisions.md](docs/decisions.md).

## Layout

```
src/main/java/io/github/manojmadd/api
  config/      Environment, Target, FrameworkConfig (Owner), ConfigManager
  specs/       SpecFactory, ReportingFilter
  auth/        Credentials, TokenService
  clients/     StatusClient, AuthClient, UsersClient, ProductsClient, BrandsClient, CategoriesClient,
               CartClient, InvoicesClient, PaymentClient, FavoritesClient, MessagesClient,
               ReportsClient, PostcodeClient, GatewayClient
  models/      records for every request and response
  data/        UserBuilder, InvoiceBuilder, PaymentDetails, Passwords, KnownAddress, AddressResolver, JsonData
  reporting/   ExtentManager, TestListener, SuiteListener, RetryAnalyzer, ApiCallLog, StepLogger
  mock/        PaymentGatewayMock (WireMock)
src/test/java/io/github/manojmadd/api
  tests/       smoke, auth, catalogue, cart, checkout, account, admin, contract, mock, karate
  bdd/         ShopSteps, CucumberTestNgRunner
  support/     BaseApiTest, TestUsers, Catalogue, Carts, Schemas, PaymentCase
src/test/resources
  config/      dev|qa|prod.properties      schemas/   JSON schemas      data/   payment-matrix.json
  features/    Cucumber                    karate/    Karate            suites/ TestNG suite XML
```

## CI

* **GitHub Actions** ([ci.yml](.github/workflows/ci.yml)): static checks, then smoke, contract,
  mock, bdd and karate on every push; full regression nightly and on demand with suite/target
  inputs. The API is reachable from hosted runners (checked in the M0 spike), so no self-hosted
  runner is needed.
* **Jenkins** ([Jenkinsfile](Jenkinsfile)): parameterised declarative pipeline, weekday timer
  runs regression, JUnit + Extent published.
* **GitLab CI** ([.gitlab-ci.yml](.gitlab-ci.yml)) and a [Dockerfile](Dockerfile) for the same.

## Test data and demo quirks worth knowing

* Data is re-seeded hourly; nothing is hard-coded, the catalogue is read live.
* The shared `customer@` account locks after 3 wrong passwords; tests register their own users.
* Breached passwords are rejected; passwords are random.
* `POST /invoices` validates city/state against the postcode lookup; GB returns no state and
  cannot be invoiced.
* Eco-friendly products carry a 5 % discount; totals are asserted net of discounts.

## License

MIT
