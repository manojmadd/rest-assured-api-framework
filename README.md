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

> **Status: complete.** Built, pushed and green in CI (static checks, smoke, contract, mock, bdd, karate);
> the full regression passes locally 128/128. This is one of three frameworks that share the same design approach:
> [playwright-ts-framework](https://github.com/manojmadd/playwright-ts-framework) (UI + API + SQL, TypeScript) ·
> [selenium-java-hybrid-framework](https://github.com/manojmadd/selenium-java-hybrid-framework) (UI of the same shop, Java) ·
> **rest-assured-api-framework** (this repo: API, Java).

## Contents

1. [What is in it](#what-is-in-it)
2. [Run it yourself](#run-it-yourself) (prerequisites, first run, picking tests, reports, CI, Docker, troubleshooting)
3. [Healthcare e-commerce mapping](#healthcare-e-commerce-mapping)
4. [Design in one minute](#design-in-one-minute)
5. [Layout](#layout)
6. [CI](#ci)
7. [Test data and demo quirks](#test-data-and-demo-quirks-worth-knowing)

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

Suites: `smoke` (gate, 11 tests), `regression` (everything live), `payments`, `contract`,
`mock` (WireMock gateway, offline), `bdd`, `karate`, `known-gaps` (expected to fail on the demo).

## Run it yourself

### 1. Prerequisites

| Tool | Version | Check |
| --- | --- | --- |
| JDK | 21 or newer ([Temurin](https://adoptium.net) works), `JAVA_HOME` pointing at it | `java -version` |
| Git | any recent | `git --version` |
| Internet | the Toolshop API is public; only the `mock` suite runs fully offline | |

No browser, no Maven install, no Postman: the wrapper (`mvnw` / `mvnw.cmd`) downloads Maven 3.9 on first use and
everything else is a Maven dependency.

### 2. First run (about three minutes, most of it downloading dependencies)

```bash
git clone https://github.com/manojmadd/rest-assured-api-framework.git
cd rest-assured-api-framework
./mvnw verify -Dsuite=smoke
```

**Windows (PowerShell or Command Prompt):** replace `./mvnw` with `.\mvnw.cmd` in every command on this page.

The build compiles, runs the formatting and style gates, waits until the API answers (readiness gate), then runs the
11 smoke tests on 4 threads: browse the catalogue, register, log in, fill a cart, check a payment, create an invoice.
Every request is logged as `GET https://api.practicesoftwaretesting.com/products -> 200 (540 ms)`, and the run ends with
`Tests run: 11, Failures: 0` and `BUILD SUCCESS`. The Extent report path is printed on the last log line.

No internet? Run the mocked card gateway instead; it starts WireMock on port 8089 and needs nothing outside the JVM:

```bash
./mvnw verify -Dsuite=mock
```

### 3. Pick what to run

| Goal | Command |
| --- | --- |
| The full live suite | `./mvnw verify -Dsuite=regression -Dretry=1` (about 2 minutes) |
| One suite | `./mvnw verify -Dsuite=payments` (`smoke`, `regression`, `payments`, `contract`, `mock`, `bdd`, `karate`, `known-gaps`) |
| One test class | `./mvnw verify -Dtest=LoginTests` (the suite XML is ignored, listeners still apply) |
| One test method | `./mvnw verify -Dtest=HealthTests#statusEndpointIsUp` |
| Cucumber scenarios | `./mvnw verify -Dsuite=bdd` · by tag: `./mvnw verify -Dsuite=bdd "-Dcucumber.filter.tags=@payments"` |
| Karate scenarios | `./mvnw verify -Dsuite=karate` |
| The defect-seeded build | `./mvnw verify -Dsuite=smoke -Dtarget=with-bugs` (fails where the build drifted: [report](docs/reports/with-bugs-run.md)) |
| The documented API gaps | `./mvnw verify -Dsuite=known-gaps` (expected to fail; that is the point) |
| Skip the readiness probe | add `-DskipEnvironmentGate=true` (useful for a single quick test) |
| Compile and gates only, no tests | `./mvnw -DskipTests verify` |
| Fix formatting | `./mvnw spotless:apply` |

| Switch | Values | Default |
|---|---|---|
| `-Dsuite` | smoke, regression, payments, contract, mock, bdd, karate, known-gaps | smoke |
| `-Denv` | dev, qa, prod → `src/test/resources/config/<env>.properties` | qa |
| `-Dtarget` | main, with-bugs | main |
| `-Dretry` | retries per failed test (retried tests are labelled in the report) | 0 |
| `-Dcucumber.filter.tags` | tag expression for the `bdd` suite | all |
| `-Dapi.baseUrl` | override the host (self-hosted copy, proxy) | target default |
| `-Dmock.port` | WireMock port for the `mock` suite | 8089 |

The test classes live under `src/test/java/io/github/manojmadd/api/tests`: `HealthTests`, `LoginTests`,
`RegistrationTests`, `ProfileTests`, `ProductTests`, `BrandAndCategoryTests`, `CartTests`, `PaymentCheckTests`,
`InvoiceTests`, `FavoriteTests`, `ContactTests`, `AdminTests`, `ContractTests`, `NegativeInputTests`,
`PaymentGatewayTests`.

### 4. Read the results

| Output | Where |
| --- | --- |
| Extent report (one per run; the last five exchanges of each failed test attached, token masked) | `target/reports/extent-<timestamp>.html` |
| Cucumber report | `target/reports/cucumber.html`, `target/reports/cucumber.json` |
| Karate report | `target/reports/karate/` |
| Surefire / JUnit XML (for CI tools) | `target/surefire-reports/` |
| Framework log | `logs/framework.log` |

### 5. Run it in CI or Docker

- **GitHub Actions**, automatic (`ci.yml`, the badge): on every push and pull request, static checks and then
  smoke, contract, mock, bdd and karate in parallel jobs; the full regression every weekday night. The API is
  reachable from hosted runners, so nothing self-hosted is needed.
- **GitHub Actions, by hand**: **Actions → ci → Run workflow**, pick a suite (`regression` by default) and a target
  (`main` or `with-bugs`). Reports are attached to the run as artifacts.
- **Jenkins** (`Jenkinsfile`): Pipeline job "from SCM" pointing at this repo; parameters suite/env/target/retry,
  weekday timer runs the regression, JUnit + Extent published.
- **GitLab CI** (`.gitlab-ci.yml`): same shape, `eclipse-temurin:21-jdk` image.
- **Docker**:

  ```bash
  docker build -t api-tests .
  docker run --rm -e SUITE=smoke api-tests                      # SUITE, ENV, TARGET, RETRY are overridable
  docker run --rm -e SUITE=regression -e RETRY=1 api-tests
  ```

### 6. If something goes wrong

| Symptom | Cause and fix |
| --- | --- |
| `JAVA_HOME is not defined` / `java` not found | Install JDK 21 and point `JAVA_HOME` at it; `./mvnw -v` must print Java 21 |
| Readiness gate logs 500s for a while at the top of the hour | The demo re-seeds its data hourly and answers 500 on every route for a few seconds; the gate waits up to 90 s, retries pause 5 s. Nothing to fix |
| HTTP 423 / "account locked" | Three wrong passwords lock a demo account for an hour. Tests register their own users; do not log in by hand with wrong passwords |
| `HTTP/1.1 header parser received no bytes` | A stale keep-alive socket under parallel load; the filter resends once and logs a warning. Rerun if it persists |
| `Address already in use` on 8089 | Another WireMock or app holds the port: `-Dmock.port=8090` |
| `known-gaps` suite fails | Expected: those five tests document what the demo gets wrong ([list](docs/reports/known-gaps.md)) |
| `with-bugs` target fails almost everything | Expected: that host serves an older contract ([report](docs/reports/with-bugs-run.md)) |
| Spotless or Checkstyle fails the build | `./mvnw spotless:apply`; `Thread.sleep` and `System.out` are banned by design |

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
* **Readiness gate.** Before a live suite starts, `/status` and `POST /carts` are probed until they
  answer below 500, so an hourly demo re-seed does not fail a whole run.
* **Three layers, one implementation.** TestNG is the engine; Cucumber adds readable scenarios;
  Karate is a five-scenario sample. All run under one Surefire run.
* **Known gaps are tests, not deletions.** Five behaviours the demo gets wrong are kept as
  failing tests in their own suite.
* **Schemas assert the contract, not the seed data.** Lists on a shared demo contain other
  visitors' records, so schemas check types and required keys, never value patterns.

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
  reporting/   ExtentManager, TestListener, SuiteListener, RetryAnalyzer, EnvironmentGate, ApiCallLog, StepLogger
  mock/        PaymentGatewayMock (WireMock)
src/test/java/io/github/manojmadd/api
  tests/       smoke, auth, catalogue, cart, checkout, account, admin, contract, mock, karate
  bdd/         ShopSteps, CucumberTestNgRunner
  support/     BaseApiTest, TestUsers, Catalogue, Carts, Schemas, PaymentCase
src/test/resources
  config/      dev|qa|prod.properties      schemas/   JSON schemas      data/   payment-matrix.json
  features/    Cucumber                    karate/    Karate            suites/ TestNG suite XML
```

Quality gates run on every build: Spotless (google-java-format), Checkstyle (bans `Thread.sleep` and `System.out`),
Maven Enforcer (JDK 21+, Maven 3.9+).

## CI

* **GitHub Actions** ([ci.yml](.github/workflows/ci.yml)): static checks, then smoke, contract,
  mock, bdd and karate on every push; full regression nightly and on demand with suite/target
  inputs. The API is reachable from hosted runners (checked in the M0 spike), so no self-hosted
  runner is needed.
* **Jenkins** ([Jenkinsfile](Jenkinsfile)): parameterised declarative pipeline, weekday timer
  runs regression, JUnit + Extent published.
* **GitLab CI** ([.gitlab-ci.yml](.gitlab-ci.yml)) and a [Dockerfile](Dockerfile) for the same.

## Test data and demo quirks worth knowing

* Data is re-seeded hourly; nothing is hard-coded, the catalogue is read live. For a few seconds
  at the top of the hour every route answers 500; the readiness gate and retry pause absorb it.
* The shared `customer@` account locks after 3 wrong passwords; tests register their own users.
  Forgot-password really resets the password, so it runs on a throwaway user too.
* Breached passwords are rejected; passwords are random.
* `POST /invoices` validates city/state against the postcode lookup; GB returns no state and
  cannot be invoiced, so addresses come from IN, NL and US.
* Eco-friendly products carry a 5 % discount; totals are asserted net of discounts.
* The `with-bugs` host serves an older contract (flat address, integer ids, no carts or invoices),
  so it is a drift report, not a CI gate.

## Related repositories

| Repository | Stack | Scope |
| --- | --- | --- |
| [playwright-ts-framework](https://github.com/manojmadd/playwright-ts-framework) | Playwright, TypeScript, zod, node:sqlite | UI on 3 engines + API + SQL reconciliation |
| [selenium-java-hybrid-framework](https://github.com/manojmadd/selenium-java-hybrid-framework) | Java 21, Selenium 4, TestNG, Cucumber | Web UI of the same shop, CAPTCHA/OTP policy, payment matrix, Grid |
| **rest-assured-api-framework** (this one) | Java 21, REST Assured 7, TestNG, Cucumber, Karate, WireMock | REST API, contract tests, mocked gateway |

## License

MIT
