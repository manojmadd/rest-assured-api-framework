package io.github.manojmadd.api.models;

import java.util.Map;

/** Body of POST /payment/check. Details are a free map because each method has its own shape. */
public record PaymentRequest(PaymentMethod paymentMethod, Map<String, Object> paymentDetails) {}
