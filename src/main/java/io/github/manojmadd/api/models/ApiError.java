package io.github.manojmadd.api.models;

import java.util.List;
import java.util.Map;

/** Laravel validation/auth error envelope: a message plus field -> reasons for 422s. */
public record ApiError(String message, Map<String, List<String>> errors) {
  public List<String> reasonsFor(String field) {
    return errors == null ? List.of() : errors.getOrDefault(field, List.of());
  }
}
