package io.github.manojmadd.api.models;

import java.util.List;

public record CartResponse(
    String id,
    Double additionalDiscountPercentage,
    Double lat,
    Double lng,
    List<CartItemResponse> cartItems) {}
