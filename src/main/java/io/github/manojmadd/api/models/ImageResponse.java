package io.github.manojmadd.api.models;

public record ImageResponse(
    String id,
    String byName,
    String byUrl,
    String sourceName,
    String sourceUrl,
    String fileName,
    String title) {}
