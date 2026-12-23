package io.github.manojmadd.api.models;

/** Postal address as the API stores it on a user. Field names follow the API (snake_case). */
public record Address(
    String street,
    String houseNumber,
    String city,
    String state,
    String country,
    String postalCode) {}
