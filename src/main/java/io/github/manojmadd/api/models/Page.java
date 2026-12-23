package io.github.manojmadd.api.models;

import java.util.List;

/** Laravel-style paginated envelope used by products, invoices, messages, users. */
public record Page<T>(
    Integer currentPage,
    List<T> data,
    Integer from,
    Integer lastPage,
    Integer perPage,
    Integer to,
    Integer total) {}
