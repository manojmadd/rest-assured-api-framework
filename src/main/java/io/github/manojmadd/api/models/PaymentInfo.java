package io.github.manojmadd.api.models;

/** The payment block embedded in an invoice read: method plus the stored (masked) details. */
public record PaymentInfo(String paymentMethod, Object paymentDetails) {}
