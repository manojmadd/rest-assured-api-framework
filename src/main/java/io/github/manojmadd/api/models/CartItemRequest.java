package io.github.manojmadd.api.models;

/** Body of POST /carts/{id} and PUT /carts/{id}/product/quantity. */
public record CartItemRequest(String productId, Integer quantity) {}
