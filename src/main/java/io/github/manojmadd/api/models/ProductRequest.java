package io.github.manojmadd.api.models;

/** Body of POST/PUT /products (admin). */
public record ProductRequest(
    String name,
    String description,
    Double price,
    String categoryId,
    String brandId,
    String productImageId,
    Boolean isLocationOffer,
    Boolean isRental,
    String co2Rating) {}
