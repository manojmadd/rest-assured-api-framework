package io.github.manojmadd.api.models;

public record InvoiceLineResponse(
    String id,
    String invoiceId,
    String productId,
    Integer quantity,
    Double unitPrice,
    Double discountPercentage,
    Double discountedPrice,
    ProductResponse product) {}
