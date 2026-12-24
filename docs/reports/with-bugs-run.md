# Run against the with-bugs build (2026-12-24)

Target: `https://api-with-bugs.practicesoftwaretesting.com` (`-Dtarget=with-bugs`).
The main build reports version 5.0; so does the with-bugs host, but its contract is an older one.
The finding of this run is therefore less "the suite caught the injected bugs" and more "the suite
caught a contract change on an endpoint-by-endpoint basis", which is the same skill.

## Numbers

| Suite | Main build | With-bugs build |
|---|---|---|
| smoke | 11 / 11 pass | 2 pass, 7 fail, 2 skipped (fixture failed) |
| regression | 128 / 128 pass | 38 pass, 62 fail, 28 skipped |

## What the with-bugs host actually is

Probed with curl before interpreting the failures:

| Endpoint | Main | With-bugs |
|---|---|---|
| `GET /postcode-lookup` | 200, deterministic address | **404 "Resource not found"** |
| `POST /carts` | 201 `{id}` | **404** (no cart resource at all) |
| `POST /invoices` | 201 | 404 |
| `POST /users/register` | nested `address{street,city,state,country,postal_code}` | flat `address`, `city`, `country`, `postcode` strings; **response echoes the password hash** |
| `GET /products` | ULID string ids, `in_stock`, `is_rental` | integer ids, no stock flags, 26 products |
| `GET /products/search?q=' OR 1=1--` | 200 empty | **500 "Something went wrong"** |
| `POST /payment/check` with an expired card | 422 with field errors | **200 "Payment was successful"** |
| `GET /brands/{unknown}` | 404 | 200 |
| `GET /categories/tree` | string ids | integer ids (schema fails) |

## How the suite reacted

* **Fixtures fail first, loudly.** `UserBuilder` asks the postcode lookup for a valid address;
  on 404 the `@BeforeClass` fails and every test in the class is marked *skipped*, not failed,
  which is the correct signal: "could not test", not "product broke".
* **Contract tests do their job.** Every schema test failed on `id: integer found, string
  expected`; the error-envelope test failed on `brands/{unknown}` returning 200.
* **Security tests found two real bugs.** Four of the hostile-input strings produce a 500
  on `/products/search` and `/users/login`; the payment pre-check accepts every invalid detail
  row of the 16-row matrix (11 of 16 rows fail, the 5 valid rows pass).
* **Data leak.** Registering a user on this build returns the password hash in the response.
  No test asserts that today; `user.json` should gain `"not": {"required": ["password"]}`.

## Decision

The with-bugs build is not wired into CI as a gate. It is runnable on demand
(`workflow_dispatch` with `target=with-bugs`) and this document is the evidence that the suite
detects a contract drift. Adapting the clients to the old contract was rejected: it would double
the model layer to chase a build that does not match its own OpenAPI document.
