package io.github.manojmadd.api.models;

import com.fasterxml.jackson.annotation.JsonAnySetter;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Error envelope. The API answers in two shapes: the Laravel default {@code {"message": ...,
 * "errors": {field: [reasons]}}} and, on several endpoints (register, invoices), the bare field map
 * {@code {field: [reasons]}}. {@link #reasonsFor(String)} reads both, so a test does not care.
 */
@JsonIgnoreProperties(ignoreUnknown = false)
public class ApiError {
  private String message;
  private String error;
  private Map<String, List<String>> errors;
  private final Map<String, List<String>> bareFields = new HashMap<>();

  /** The envelope text: Laravel's "message", or the demo's "error" on the login endpoints. */
  public String message() {
    return message != null ? message : error;
  }

  public void setError(String error) {
    this.error = error;
  }

  /** "message" is the envelope text, or, on the contact endpoint, a validated field (array). */
  public void setMessage(Object value) {
    if (value instanceof List<?> list) {
      setBareField("message", list);
    } else if (value != null) {
      this.message = String.valueOf(value);
    }
  }

  public Map<String, List<String>> errors() {
    Map<String, List<String>> all = new HashMap<>(bareFields);
    if (errors != null) {
      all.putAll(errors);
    }
    return all;
  }

  public void setErrors(Map<String, List<String>> errors) {
    this.errors = errors;
  }

  @JsonAnySetter
  public void setBareField(String field, Object value) {
    if (value instanceof List<?> list) {
      bareFields.put(field, list.stream().map(String::valueOf).toList());
    } else if (value != null) {
      bareFields.put(field, List.of(String.valueOf(value)));
    }
  }

  public List<String> reasonsFor(String field) {
    return errors().getOrDefault(field, List.of());
  }

  public boolean hasField(String field) {
    return errors().containsKey(field);
  }
}
