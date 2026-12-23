package io.github.manojmadd.api.models;

/** Body of POST /users/register. */
public record UserRequest(
    String firstName,
    String lastName,
    Address address,
    String phone,
    String dob,
    String password,
    String email) {}
