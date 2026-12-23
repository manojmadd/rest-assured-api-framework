package io.github.manojmadd.api.models;

/** Answer of GET /postcode-lookup: the locality the API itself considers valid. */
public record PostcodeResponse(
    String street,
    String houseNumber,
    String city,
    String state,
    String country,
    String postcode) {}
