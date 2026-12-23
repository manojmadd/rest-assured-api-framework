package io.github.manojmadd.api.models;

public record FavoriteResponse(
    String id, String userId, String productId, ProductResponse product) {}
