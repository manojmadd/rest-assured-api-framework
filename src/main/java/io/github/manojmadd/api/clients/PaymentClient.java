package io.github.manojmadd.api.clients;

import io.github.manojmadd.api.models.PaymentRequest;
import io.restassured.response.Response;
import java.util.Map;

/** POST /payment/check validates payment details before an invoice is created. */
public class PaymentClient extends BaseClient {
  public Response check(PaymentRequest payment) {
    return given().body(payment).post("/payment/check");
  }

  /** Raw check for malformed-body tests. */
  public Response check(Map<String, Object> body) {
    return given().body(body).post("/payment/check");
  }
}
