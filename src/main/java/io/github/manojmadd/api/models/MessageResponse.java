package io.github.manojmadd.api.models;

public record MessageResponse(
    String id,
    String name,
    String email,
    String subject,
    String message,
    String status,
    String userId,
    String createdAt) {}
