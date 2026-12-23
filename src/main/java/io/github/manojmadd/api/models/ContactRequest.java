package io.github.manojmadd.api.models;

/** Body of POST /messages; name and email are only needed for an anonymous sender. */
public record ContactRequest(String name, String email, String subject, String message) {}
