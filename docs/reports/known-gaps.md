# Known gaps on the main build

Found by the regression run of 2026-12-23 against `https://api.practicesoftwaretesting.com`
(Toolshop API v5.0). Each test below asserts the behaviour a production API should have and
fails on the demo. They are tagged `known-gap`, excluded from every gate suite, and runnable on
their own with `-Dsuite=known-gaps` so the gap stays measurable instead of being deleted.

| # | Test | Expected | Observed | Why it matters in a pharmacy shop |
|---|---|---|---|---|
| 1 | `ProductTests.anonymousCannotCreateProduct` | 401 for an anonymous `POST /products` | 201, product created | Anyone could list a "medicine" for sale |
| 2 | `FavoriteTests.otherCustomersFavoriteIsNotReadable` | 403/404 when reading another user's favorite by id | 200 with the record | Direct-object reference leak of a patient's saved items |
| 3 | `InvoiceTests.customerCannotChangeStatus` | 403 when a customer sets an invoice status | 200, status changed | A patient could mark their own order SHIPPED |
| 4 | `InvoiceTests.rejectsInvalidCardAtCheckout` | 422 for an expired card on `POST /invoices` | 201, order created | Validation exists only in `/payment/check`; a client that skips it places an unpaid order |
| 5 | `PaymentCheckTests.rejectsUnknownMethod` | 422 for `payment_method: bitcoin` | 200 "Payment was successful" | Unknown tender accepted |

Other behaviours that were surprising but are consistent, so the tests follow them:

* Duplicate registration and duplicate favorite answer **409 Conflict**, not 422.
* Login with a missing password answers **401** `{"error": "Invalid login request"}`, not 422, and
  that body uses `error`, not `message` (the error schema accepts both).
* Several endpoints (register, invoices, messages) return the bare validation map
  `{field: [reasons]}` without the Laravel `message`/`errors` wrapper; `ApiError` reads both.
* The GB postcode lookup returns an empty `state`, and `POST /invoices` then rejects the address
  with "billing state must be a string"; GB is therefore not in `KnownAddress`.
* Contact messages have no minimum length ("short" is accepted).
* Eco-friendly products carry a 5 % discount, reported as `eco_discount_amount` on the invoice.
