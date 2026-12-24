package io.github.manojmadd.api.tests.mock;

import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.postRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.manojmadd.api.clients.GatewayClient;
import io.github.manojmadd.api.mock.PaymentGatewayMock;
import io.github.manojmadd.api.support.BaseApiTest;
import io.restassured.response.Response;
import java.util.UUID;
import org.hamcrest.Matchers;
import org.testng.annotations.AfterClass;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

/**
 * Payment-gateway failure modes against the WireMock stand-in. These are the cases a healthcare
 * checkout must handle (a declined card must not create an order, a timeout must not double charge)
 * and that no shared demo API lets you provoke on purpose.
 */
public class PaymentGatewayTests extends BaseApiTest {
  private PaymentGatewayMock gateway;
  private GatewayClient client;

  @BeforeClass(alwaysRun = true)
  public void startGateway() {
    gateway = new PaymentGatewayMock().start();
    client = new GatewayClient(gateway.baseUrl());
  }

  @AfterClass(alwaysRun = true)
  public void stopGateway() {
    if (gateway != null) {
      gateway.stop();
    }
  }

  @BeforeMethod(alwaysRun = true)
  public void resetScenarios() {
    gateway.resetScenarios();
    gateway.server().resetRequests();
  }

  @Test(
      groups = {"mock", "payments"},
      description = "A valid card is approved with a transaction id")
  public void approvesValidCard() {
    client
        .charge(PaymentGatewayMock.APPROVED_CARD, 49.90, null)
        .then()
        .statusCode(200)
        .body("status", Matchers.equalTo("APPROVED"))
        .body("transaction_id", Matchers.startsWith("txn_"))
        .body("amount", Matchers.equalTo(49.90f));
  }

  @Test(
      groups = {"mock", "payments"},
      description = "A declined card is a 402 with a reason")
  public void reportsDecline() {
    client
        .charge(PaymentGatewayMock.DECLINED_CARD, 10.0, null)
        .then()
        .statusCode(402)
        .body("status", Matchers.equalTo("DECLINED"))
        .body("reason", Matchers.equalTo("insufficient_funds"));
  }

  @Test(
      groups = {"mock", "payments"},
      description = "A gateway that hangs is cut off by the client's read timeout")
  public void timesOutInsteadOfHanging() {
    long start = System.currentTimeMillis();
    assertThatThrownBy(() -> client.charge(PaymentGatewayMock.TIMEOUT_CARD, 10.0, null))
        .satisfies(e ->
            assertThat(String.valueOf(e) + " " + String.valueOf(e.getCause()))
                .containsIgnoringCase("time"));
    assertThat(System.currentTimeMillis() - start).isLessThan(6000);
  }

  @Test(
      groups = {"mock", "payments"},
      description = "A 503 on the first attempt is retried and the second attempt succeeds")
  public void retriesFlakyGatewayOnce() {
    Response response = client.chargeWithRetry(PaymentGatewayMock.FLAKY_CARD, 10.0, "order-flaky");
    response.then().statusCode(200).body("transaction_id", Matchers.equalTo("txn_recovered"));
    gateway
        .server()
        .verify(
            2,
            postRequestedFor(urlPathEqualTo("/gateway/charge"))
                .withHeader("Idempotency-Key", equalTo("order-flaky")));
  }

  @Test(
      groups = {"mock", "payments"},
      description = "A hard 500 is retried up to three times and then reported, not swallowed")
  public void givesUpAfterThreeServerErrors() {
    client.chargeWithRetry(PaymentGatewayMock.ERROR_CARD, 10.0, "order-500").then().statusCode(500);
    gateway.server().verify(3, postRequestedFor(urlPathEqualTo("/gateway/charge")));
  }

  @Test(
      groups = {"mock", "payments"},
      description = "Submitting the same idempotency key twice yields the same transaction")
  public void idempotentResubmitDoesNotChargeTwice() {
    String first =
        client
            .charge(PaymentGatewayMock.APPROVED_CARD, 10.0, "order-42")
            .then()
            .statusCode(200)
            .extract()
            .path("transaction_id");
    String second =
        client
            .charge(PaymentGatewayMock.APPROVED_CARD, 10.0, "order-42")
            .then()
            .statusCode(200)
            .extract()
            .path("transaction_id");
    assertThat(second).isEqualTo(first).isEqualTo(PaymentGatewayMock.IDEMPOTENT_TXN);
    client.transaction(first).then().statusCode(200).body("status", Matchers.equalTo("SETTLED"));
  }

  @Test(
      groups = {"mock", "payments"},
      description = "An unknown transaction id is 404")
  public void unknownTransactionIs404() {
    client.transaction("txn_" + UUID.randomUUID()).then().statusCode(404);
  }

  @Test(
      groups = {"mock", "payments"},
      description = "An unknown card is a 422 validation error")
  public void unknownCardIsValidationError() {
    client.charge("1234567890123456", 10.0, null).then().statusCode(422);
  }
}
