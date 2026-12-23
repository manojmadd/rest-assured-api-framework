package io.github.manojmadd.api.models;

/** A product with its embedded brand, category and image. */
public record ProductResponse(
    String id,
    String name,
    String description,
    Double price,
    Boolean isLocationOffer,
    Boolean isRental,
    Boolean inStock,
    String co2Rating,
    Boolean isEcoFriendly,
    BrandResponse brand,
    CategoryResponse category,
    ImageResponse productImage) {}
