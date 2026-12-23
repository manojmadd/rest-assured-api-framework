package io.github.manojmadd.api.models;

import com.fasterxml.jackson.annotation.JsonValue;

/** The five payment methods the shop accepts; the wire value is the kebab-case id. */
public enum PaymentMethod {
  BANK_TRANSFER("bank-transfer"),
  CASH_ON_DELIVERY("cash-on-delivery"),
  CREDIT_CARD("credit-card"),
  BUY_NOW_PAY_LATER("buy-now-pay-later"),
  GIFT_CARD("gift-card");

  private final String wire;

  PaymentMethod(String wire) {
    this.wire = wire;
  }

  @JsonValue
  public String wire() {
    return wire;
  }

  public static PaymentMethod fromWire(String value) {
    for (PaymentMethod m : values()) {
      if (m.wire.equalsIgnoreCase(value) || m.name().equalsIgnoreCase(value)) {
        return m;
      }
    }
    throw new IllegalArgumentException("Unknown payment method: " + value);
  }
}
