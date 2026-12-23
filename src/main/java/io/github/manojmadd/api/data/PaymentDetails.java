package io.github.manojmadd.api.data;

import io.github.manojmadd.api.models.PaymentMethod;
import io.github.manojmadd.api.models.PaymentRequest;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Valid payment-detail maps per method, in the shape POST /payment/check and POST /invoices expect.
 * Values are the demo shop's accepted formats (any 16-digit card, future expiry, 3-digit CVV).
 */
public final class PaymentDetails {
  private PaymentDetails() {}

  public static Map<String, Object> valid(PaymentMethod method) {
    Map<String, Object> d = new LinkedHashMap<>();
    switch (method) {
      case CREDIT_CARD -> {
        d.put("credit_card_number", "4111-1111-1111-1111");
        d.put("expiration_date", "12/2030");
        d.put("cvv", "123");
        d.put("card_holder_name", "Test Customer");
      }
      case BANK_TRANSFER -> {
        d.put("bank_name", "Demo Bank");
        d.put("account_name", "Test Customer");
        d.put("account_number", "123456789");
      }
      case GIFT_CARD -> {
        d.put("gift_card_number", "ABCD1234EFGH5678");
        d.put("validation_code", "1234");
      }
      case BUY_NOW_PAY_LATER -> d.put("monthly_installments", "3");
      case CASH_ON_DELIVERY -> {
        // nothing to validate
      }
      default -> throw new IllegalArgumentException("Unhandled method " + method);
    }
    return d;
  }

  public static PaymentRequest validRequest(PaymentMethod method) {
    return new PaymentRequest(method, valid(method));
  }

  /** A copy of the valid map with one field replaced; used by the negative payment matrix. */
  public static Map<String, Object> with(PaymentMethod method, String field, Object value) {
    Map<String, Object> d = valid(method);
    d.put(field, value);
    return d;
  }
}
