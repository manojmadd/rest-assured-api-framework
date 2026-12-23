package io.github.manojmadd.api.models;

import java.util.List;

public record InvoiceResponse(
    String id,
    String userId,
    String invoiceDate,
    String invoiceNumber,
    String billingStreet,
    String billingCity,
    String billingCountry,
    String billingState,
    String billingPostalCode,
    Double additionalDiscountPercentage,
    Double additionalDiscountAmount,
    Double subtotal,
    Double total,
    String status,
    String statusMessage,
    Double ecoDiscountPercentage,
    Double ecoDiscountAmount,
    PaymentInfo payment,
    List<InvoiceLineResponse> invoicelines,
    String createdAt) {}
