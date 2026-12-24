package io.github.manojmadd.api.mock;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.matchingJsonPath;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathMatching;

import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.core.WireMockConfiguration;
import com.github.tomakehurst.wiremock.stubbing.Scenario;
import io.github.manojmadd.api.config.ConfigManager;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * A stand-in for the card processor the shop would call in production. The public demo API has no
 * gateway we may break, so the behaviours a payment integration must survive (decline, timeout,
 * flaky 5xx, duplicate submit) are scripted here with WireMock. Card numbers select the behaviour,
 * the way real sandboxes (Stripe, Adyen) do with magic test cards.
 */
public final class PaymentGatewayMock {
  private static final Logger LOG = LogManager.getLogger(PaymentGatewayMock.class);

  public static final String APPROVED_CARD = "4111111111111111";
  public static final String DECLINED_CARD = "4000000000000002";
  public static final String TIMEOUT_CARD = "4000000000000069";
  public static final String FLAKY_CARD = "4000000000000119";
  public static final String ERROR_CARD = "4000000000000127";
  public static final String FLAKY_SCENARIO = "flaky gateway";
  public static final String IDEMPOTENT_TXN = "txn_idem_0001";

  /** Handlebars template: a random id and the amount echoed back from the request. */
  private static final String APPROVED_BODY =
      "{\"status\":\"APPROVED\","
          + "\"transaction_id\":\"txn_{{randomValue length=8 type='ALPHANUMERIC'}}\","
          + "\"amount\":{{jsonPath request.body '$.amount'}} }";

  private final WireMockServer server;

  public PaymentGatewayMock() {
    this(ConfigManager.config().mockPort());
  }

  public PaymentGatewayMock(int port) {
    this.server = new WireMockServer(WireMockConfiguration.options().port(port));
  }

  public PaymentGatewayMock start() {
    server.start();
    registerStubs();
    LOG.info("Payment gateway mock listening on {}", baseUrl());
    return this;
  }

  public void stop() {
    server.stop();
  }

  public String baseUrl() {
    return "http://localhost:" + server.port();
  }

  public WireMockServer server() {
    return server;
  }

  /** Puts the flaky scenario back at its first state, so a test can start from "will fail once". */
  public void resetScenarios() {
    server.resetScenarios();
  }

  private void registerStubs() {
    // happy path
    server.stubFor(
        post(urlPathEqualTo("/gateway/charge"))
            .withRequestBody(matchingJsonPath("$.card", equalTo(APPROVED_CARD)))
            .willReturn(json(200, APPROVED_BODY)));
    // declined by the issuer
    server.stubFor(
        post(urlPathEqualTo("/gateway/charge"))
            .withRequestBody(matchingJsonPath("$.card", equalTo(DECLINED_CARD)))
            .willReturn(json(402, "{\"status\":\"DECLINED\",\"reason\":\"insufficient_funds\"}")));
    // gateway hangs longer than the client is willing to wait
    server.stubFor(
        post(urlPathEqualTo("/gateway/charge"))
            .withRequestBody(matchingJsonPath("$.card", equalTo(TIMEOUT_CARD)))
            .willReturn(json(200, "{\"status\":\"APPROVED\"}").withFixedDelay(6000)));
    // hard failure
    server.stubFor(
        post(urlPathEqualTo("/gateway/charge"))
            .withRequestBody(matchingJsonPath("$.card", equalTo(ERROR_CARD)))
            .willReturn(json(500, "{\"status\":\"ERROR\",\"reason\":\"internal\"}")));
    // flaky: first call 503, second call approved (WireMock scenario state machine)
    server.stubFor(
        post(urlPathEqualTo("/gateway/charge"))
            .withRequestBody(matchingJsonPath("$.card", equalTo(FLAKY_CARD)))
            .inScenario(FLAKY_SCENARIO)
            .whenScenarioStateIs(Scenario.STARTED)
            .willReturn(json(503, "{\"status\":\"UNAVAILABLE\"}").withHeader("Retry-After", "1"))
            .willSetStateTo("recovered"));
    server.stubFor(
        post(urlPathEqualTo("/gateway/charge"))
            .withRequestBody(matchingJsonPath("$.card", equalTo(FLAKY_CARD)))
            .inScenario(FLAKY_SCENARIO)
            .whenScenarioStateIs("recovered")
            .willReturn(
                json(200, "{\"status\":\"APPROVED\",\"transaction_id\":\"txn_recovered\"}")));
    // idempotency: the same key always yields the same transaction, never a second charge
    server.stubFor(
        post(urlPathEqualTo("/gateway/charge"))
            .withHeader("Idempotency-Key", equalTo("order-42"))
            .atPriority(1)
            .willReturn(
                json(
                    200,
                    "{\"status\":\"APPROVED\",\"transaction_id\":\"" + IDEMPOTENT_TXN + "\"}")));
    // lookups
    server.stubFor(
        get(urlPathEqualTo("/gateway/transactions/" + IDEMPOTENT_TXN))
            .willReturn(
                json(
                    200,
                    "{\"transaction_id\":\"" + IDEMPOTENT_TXN + "\",\"status\":\"SETTLED\"}")));
    server.stubFor(
        get(urlPathMatching("/gateway/transactions/.*"))
            .atPriority(10)
            .willReturn(json(404, "{\"message\":\"transaction not found\"}")));
    // anything else is a validation error
    server.stubFor(
        post(urlPathEqualTo("/gateway/charge"))
            .atPriority(20)
            .willReturn(json(422, "{\"message\":\"unknown card\"}")));
  }

  private static com.github.tomakehurst.wiremock.client.ResponseDefinitionBuilder json(
      int status, String body) {
    return aResponse()
        .withStatus(status)
        .withHeader("Content-Type", "application/json")
        .withBody(body)
        .withTransformers("response-template");
  }
}
