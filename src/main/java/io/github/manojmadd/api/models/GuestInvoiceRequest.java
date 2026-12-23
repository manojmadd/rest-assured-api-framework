package io.github.manojmadd.api.models;

import java.util.Map;

/** Body of POST /invoices/guest: an invoice request plus the guest's identity. */
public record GuestInvoiceRequest(
    String billingStreet,
    String billingCity,
    String billingState,
    String billingCountry,
    String billingPostalCode,
    PaymentMethod paymentMethod,
    Map<String, Object> paymentDetails,
    String cartId,
    String guestEmail,
    String guestFirstName,
    String guestLastName) {}
