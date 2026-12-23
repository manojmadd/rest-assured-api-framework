package io.github.manojmadd.api.models;

/** Body of POST /users/login. */
public record LoginRequest(String email, String password) {}
