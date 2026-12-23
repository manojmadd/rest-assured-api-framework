package io.github.manojmadd.api.models;

/** JWT envelope returned by login and refresh. */
public record LoginResponse(String accessToken, String tokenType, Integer expiresIn) {}
