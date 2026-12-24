package io.github.manojmadd.api.tests.checkout;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.core.type.TypeReference;
import io.github.manojmadd.api.clients.PaymentClient;
import io.github.manojmadd.api.data.JsonData;
import io.github.manojmadd.api.data.PaymentDetails;
import io.github.manojmadd.api.models.ApiError;
import io.github.manojmadd.api.models.PaymentMethod;
import io.github.manojmadd.api.models.PaymentRequest;
import io.github.manojmadd.api.support.BaseApiTest;
import io.github.manojmadd.api.support.PaymentCase;
import io.restassured.response.Response;
import java.util.List;
import java.util.Map;
import org.hamcrest.Matchers;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

/**
 * POST /payment/check, driven by data/payment-matrix.json: one valid row per method plus the
 * field-level rejections. In the mapped healthcare shop this is the "pay for the prescription"
 * step, so the matrix is the regression net for every payment type the shop accepts.
 */
public class PaymentCheckTests extends BaseApiTest {
  private final PaymentClient payment = new PaymentClient();

  @DataProvider(parallel = true)
  public Object[][] paymentMatrix() {
    return JsonData.rows("data/payment-matrix.json", new TypeReference<List<PaymentCase>>() {});
  }

  @Test(
      groups = {"regression", "payments"},
      dataProvider = "paymentMatrix",
      description = "Each payment method accepts valid details and rejects each bad field")
  public void validatesPaymentDetails(PaymentCase row) {
    PaymentMethod method = PaymentMethod.fromWire(row.method());
    Map<String, Object> details =
        row.field() == null
            ? PaymentDetails.valid(method)
            : PaymentDetails.with(method, row.field(), row.value());
    Response response = payment.check(new PaymentRequest(method, details));
    response.then().statusCode(row.expectedStatus());
    if (row.expectedStatus() == 200) {
      response.then().body("message", Matchers.equalTo("Payment was successful"));
    } else {
      ApiError error = response.as(ApiError.class);
      assertThat(error.reasonsFor(row.errorField())).as(row.label()).isNotEmpty();
    }
  }

  @Test(
      groups = {"smoke", "regression", "payments"},
      description = "Every method's valid details pass the check")
  public void allMethodsAcceptValidDetails() {
    for (PaymentMethod method : PaymentMethod.values()) {
      payment
          .check(PaymentDetails.validRequest(method))
          .then()
          .statusCode(200)
          .body("message", Matchers.equalTo("Payment was successful"));
    }
  }

  @Test(
      groups = {"known-gap", "payments"},
      description =
          "KNOWN GAP: an unknown payment method is accepted (expected 422, API answers 200)")
  public void rejectsUnknownMethod() {
    payment
        .check(Map.of("payment_method", "bitcoin", "payment_details", Map.of()))
        .then()
        .statusCode(422)
        .body("errors.payment_method", Matchers.notNullValue());
  }

  @Test(
      groups = {"regression", "payments"},
      description = "Credit card details are not accepted when the method says bank transfer")
  public void detailsMustMatchMethod() {
    payment
        .check(
            new PaymentRequest(
                PaymentMethod.BANK_TRANSFER, PaymentDetails.valid(PaymentMethod.CREDIT_CARD)))
        .then()
        .statusCode(422);
  }
}
