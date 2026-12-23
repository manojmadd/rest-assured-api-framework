package io.github.manojmadd.api.models;

import java.util.Map;

/**
 * Body of POST /invoices. The billing city/state must be the ones the postcode lookup returns for
 * country + postal code, or the API answers 422 (rule AddressMatchesCountry).
 */
public record InvoiceRequest(
    String billingStreet,
    String billingCity,
    String billingState,
    String billingCountry,
    String billingPostalCode,
    PaymentMethod paymentMethod,
    Map<String, Object> paymentDetails,
    String cartId) {}
