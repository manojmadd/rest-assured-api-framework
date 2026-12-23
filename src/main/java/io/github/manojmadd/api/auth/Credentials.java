package io.github.manojmadd.api.auth;

/** Email + password of an account the suite can log in as. */
public record Credentials(String email, String password) {}
