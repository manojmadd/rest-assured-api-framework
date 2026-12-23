package io.github.manojmadd.api.support;

/** One row of data/payment-matrix.json. */
public record PaymentCase(
    String label,
    String method,
    String field,
    Object value,
    int expectedStatus,
    String errorField) {
  @Override
  public String toString() {
    return label;
  }
}
