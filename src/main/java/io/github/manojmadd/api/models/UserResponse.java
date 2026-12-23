package io.github.manojmadd.api.models;

/** A user as returned by register, /users/me and the admin user endpoints. */
public record UserResponse(
    String id,
    String firstName,
    String lastName,
    Address address,
    String phone,
    String dob,
    String email,
    String provider,
    Boolean totpEnabled,
    Boolean enabled,
    Integer failedLoginAttempts,
    String role,
    String createdAt) {}
