package io.github.manojmadd.api.models;

public record CartItemResponse(
    String id,
    Integer quantity,
    Double discountPercentage,
    String cartId,
    String productId,
    ProductResponse product) {}
