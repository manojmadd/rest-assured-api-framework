# Decisions

Numbered so a commit or a review can point at one. Each has the problem, the choice, and what
was rejected.

## Target and scope

1. **Toolshop API as the system under test.** It has an OpenAPI document, JWT auth, two roles,
   carts, invoices and five payment methods: enough surface for a real framework. The same
   demo backs the Selenium framework, so the two repos tell one story. Rejected: reqres.in
   (now key-gated), JSONPlaceholder (read-only fake), Petstore (no auth flows).
2. **Healthcare e-commerce mapping lives in the README only.** The code uses the API's own
   names (product, cart, invoice); a mapping table explains how each flow corresponds to
   medicines, equipment and prescriptions. Renaming classes to "Medicine" would lie about the
   payloads.
3. **No UI, no browser.** This repo covers the API layer; the Selenium repo covers the UI.
4. **With-bugs twin as a second target.** `-Dtarget=with-bugs` points the same suite at the
   build that ships deliberate defects; a framework that cannot fail there is not testing.

## Stack

5. **REST Assured 7.** Ships without Groovy and on the JDK HTTP client; smaller classpath,
   `Duration` timeouts. Cost: `json-path` is a separate module and the object mapper must be
   installed in the global config (see 12).
6. **TestNG over JUnit 5** for suite XML files, method-level parallelism and `IRetryAnalyzer`,
   matching the Selenium repo so one set of conventions serves both.
7. **Cucumber 8 as a thin BDD layer, not the main runner.** Business-readable scenarios for
   the flows a product owner reviews; everything else stays in plain TestNG where data
   providers and parallelism are simpler.
8. **Karate as a five-scenario sample.** Shows the schema-by-example style, run through
   Karate's `Runner` from a TestNG test so there is one Surefire run. JUnit engine not added.
9. **WireMock 3 for the payment gateway.** The public demo has no gateway we may break, so
   decline, timeout, flaky 5xx and idempotency are scripted locally. Rejected: mocking the
   Toolshop API itself (would test the mock, not the API).
10. **Surefire pinned to 3.5.6**: 3.6+ runs TestNG on the JUnit Platform and cannot read suite
    XML files.
11. **Spotless + Checkstyle + Enforcer in `validate`**, same rules as the Selenium repo.

## Core design

12. **Snake_case Jackson mapper installed globally.** REST Assured 7 resolves the mapper for
    `as(Class)` from `RestAssured.config`, not from the request spec; a spec-only config left
    every record field null. `SpecFactory` sets `RestAssured.config` in a static block.
13. **Records for every payload.** Immutable, no getters, `-parameters` lets Jackson bind
    constructor arguments by name.
14. **Clients return `Response`, never typed objects.** A test chooses the assertion (status,
    schema, time, body); a client that returned a record would hide the 422 cases.
15. **Schema checks on the raw JSON tree.** Re-serialising a record would hide fields the
    record does not know. `Schemas.assertNodeMatches` cuts the node out of the raw body.
16. **Separate schemas for POST /invoices (201) and GET /invoices/{id}.** The create answer is
    a slim receipt without status, lines or payment; the read has them. One schema for both
    would either miss fields or fail the create.

## Test data

17. **Fresh user per test (class).** The shared demo customer locks after three wrong
    passwords and is used by everyone online. Register costs one call; a lockout costs an hour.
18. **Random strong passwords.** The API rejects breached passwords; fixed values fail.
19. **Addresses come from the API's own postcode lookup.** `POST /invoices` validates
    city/state against `GET /postcode-lookup` for country + postcode (rule
    `AddressMatchesCountry`); any hand-written city is a 422. `AddressResolver` resolves one of
    four `KnownAddress` inputs and caches the answer.
20. **Catalogue is read live, never hard-coded.** Data is re-seeded hourly and ids change; cart
    tests pick an in-stock, non-rental product.
21. **Payment matrix in JSON, not Excel.** Sixteen rows (valid per method plus each field
    rejection) in `data/payment-matrix.json`, loaded by `JsonData` into a record. Excel adds a
    dependency and binary diffs for no gain at this size.
22. **Gift card format from the source.** The demo's rule is 16 alphanumerics plus a 4-char
    code (`App\Payments\GiftCard`), not the 12-digit format first assumed.
23. **Invoice total asserted net of discounts.** Eco-friendly products carry a 5 % discount;
    the test checks `subtotal == price × qty` and `total == subtotal − discounts`.

## Reporting and CI

24. **Last five exchanges attached to a failed test.** `ReportingFilter` keeps them per
    thread; the listener writes them into Extent with the token masked.
25. **GitHub Actions runs the live suites.** The M0 spike proved the API host answers 200 from
    hosted runners for curl, Java and browser user agents, unlike the UI, which sits behind a
    bot challenge. Smoke, contract, mock, BDD and Karate run on every push; regression nightly.
26. **Retries are diagnostic.** `-Dretry=1` in CI; a retried pass is labelled flaky in the
    report, never hidden.
27. **Jenkinsfile and GitLab CI kept equivalent.** Same stages, same switches, so the pipeline
    story does not depend on one vendor.
28. **One resend on a stale keep-alive connection.** Under four parallel threads the API
    closes idle connections and the JDK client fails with "header parser received no bytes"
    (about 2 of 130 calls per run). The request never reached the server, so
    `ReportingFilter` resends it once and logs a warning; anything else propagates. Rejected:
    retrying whole tests (hides the cause), serial execution (3x slower).
29. **Known gaps are quarantined tests.** Five behaviours the demo gets wrong (anonymous product
    creation, favorite IDOR, customer status change, unvalidated card at checkout, unknown payment
    method) stay as tests tagged `known-gap` in their own suite, expected to fail on main, so the
    gap is measurable and the gate stays green for the right reasons.
30. **No test calls forgot-password on a shared user.** The demo resets the password on that
    call, which silently broke every later login in the class; the test now uses its own user.
31. **With-bugs host is evidence, not a gate.** It turned out to serve an older contract (flat
    address, integer ids, no carts/invoices/postcode lookup), so most of the suite cannot even
    build its fixtures there. Its run is documented once in `docs/reports/with-bugs-run.md` and
    stays available through `workflow_dispatch`; the clients were not forked to fit it.
32. **Schemas assert the contract, not the seed data.** The demo is shared; other visitors create
    brands with upper-case slugs. A `pattern` on `slug` failed the contract job in CI although
    the API had done nothing wrong, so list schemas check types and required keys only. Gate
    suites also exclude the `known-gap` group explicitly, since two of those tests carry the
    `security` tag that the contract suite includes.
33. **Readiness gate before every suite, pause before every retry.** A CI run that started at
    08:00:08 UTC saw 500 from every route for five seconds: the demo re-seeds on the hour. The
    suite listener now probes `GET /status` and `POST /carts` until both answer below 500 (up
    to 90 s), and a retry waits 5 s before it starts. Disable the gate with
    `-DskipEnvironmentGate=true` (the mock suite does not need it). Rejected: retrying 5xx
    inside the HTTP filter, which would hide the 500s the hostile-input tests exist to catch.
