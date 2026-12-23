package io.github.manojmadd.api.models;

import java.util.List;

/** A category; the tree endpoint fills sub_categories recursively. */
public record CategoryResponse(
    String id, String parentId, String name, String slug, List<CategoryResponse> subCategories) {}
