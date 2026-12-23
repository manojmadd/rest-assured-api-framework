package io.github.manojmadd.api.exceptions;

/** Thrown when a run-time switch or property is missing or has an unusable value. */
public class ConfigException extends RuntimeException {
  private static final long serialVersionUID = 1L;

  public ConfigException(String message) {
    super(message);
  }
}
