package io.github.manojmadd.api.config;

import io.github.manojmadd.api.exceptions.ConfigException;
import java.util.Locale;

/**
 * Which build of the API the suite points at. MAIN is the stable demo, WITH_BUGS the twin that
 * ships deliberate defects; the same suite must fail there. The base URL can still be overridden
 * per environment with api.baseUrl, so a self-hosted copy works too.
 */
public enum Target {
  MAIN("https://api.practicesoftwaretesting.com"),
  WITH_BUGS("https://api-with-bugs.practicesoftwaretesting.com");

  private final String defaultBaseUrl;

  Target(String defaultBaseUrl) {
    this.defaultBaseUrl = defaultBaseUrl;
  }

  public String defaultBaseUrl() {
    return defaultBaseUrl;
  }

  public static Target fromSystemProperty() {
    String value = System.getProperty("target", "main").trim().toLowerCase(Locale.ROOT);
    return switch (value) {
      case "main" -> MAIN;
      case "with-bugs", "withbugs", "bugs" -> WITH_BUGS;
      default -> throw new ConfigException("Unknown target '" + value + "'. Use main or with-bugs");
    };
  }
}
