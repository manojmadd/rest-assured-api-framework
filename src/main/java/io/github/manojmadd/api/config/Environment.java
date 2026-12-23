package io.github.manojmadd.api.config;

import io.github.manojmadd.api.exceptions.ConfigException;
import java.util.Locale;

/** The deployment environments the suite can run against; selected with -Denv. */
public enum Environment {
  DEV,
  QA,
  PROD;

  public static Environment fromSystemProperty() {
    String value = System.getProperty("env", "qa");
    try {
      return valueOf(value.trim().toUpperCase(Locale.ROOT));
    } catch (IllegalArgumentException e) {
      throw new ConfigException("Unknown env '" + value + "'. Use one of: dev, qa, prod");
    }
  }

  public String fileName() {
    return name().toLowerCase(Locale.ROOT);
  }
}
