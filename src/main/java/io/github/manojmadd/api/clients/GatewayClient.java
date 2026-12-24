package io.github.manojmadd.api.clients;

import io.github.manojmadd.api.reporting.StepLogger;
import io.github.manojmadd.api.specs.SpecFactory;
import io.restassured.response.Response;
import java.time.Duration;
import java.util.Map;

/**
 * Client for the (mocked) card gateway. Carries the one piece of resilience logic the framework
 * demonstrates: a bounded retry on 5xx with an idempotency key, so a retried charge can never be
 * taken twice. Timeouts are short on purpose; a payment step must fail fast, not hang a checkout.
 */
public class GatewayClient {
  private static final int MAX_ATTEMPTS = 3;

  /** A card processor that has not answered in two seconds is treated as down. */
  public static final Duration READ_TIMEOUT = Duration.ofSeconds(2);

  private final String baseUrl;

  public GatewayClient(String baseUrl) {
    this.baseUrl = baseUrl;
  }

  public Response charge(String card, double amount, String idempotencyKey) {
    var request =
        SpecFactory.given(SpecFactory.anonymous(baseUrl, READ_TIMEOUT))
            .body(Map.of("card", card, "amount", amount, "currency", "EUR"));
    if (idempotencyKey != null) {
      request.header("Idempotency-Key", idempotencyKey);
    }
    return request.post("/gateway/charge");
  }

  /** Retries 5xx answers up to {@value #MAX_ATTEMPTS} attempts, same idempotency key each time. */
  public Response chargeWithRetry(String card, double amount, String idempotencyKey) {
    Response last = null;
    for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
      last = charge(card, amount, idempotencyKey);
      if (last.statusCode() < 500) {
        return last;
      }
      StepLogger.warn("Gateway answered " + last.statusCode() + " on attempt " + attempt);
    }
    return last;
  }

  public Response transaction(String id) {
    return SpecFactory.given(SpecFactory.anonymous(baseUrl, READ_TIMEOUT))
        .pathParam("id", id)
        .get("/gateway/transactions/{id}");
  }
}
