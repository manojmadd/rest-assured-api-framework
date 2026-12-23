package io.github.manojmadd.api.config;

import org.aeonbits.owner.ConfigFactory;

/**
 * Single place that resolves the run-time switches. Read once per JVM: tests must never read system
 * properties directly, so a switch can be renamed in one file.
 */
public final class ConfigManager {
  private static final Environment ENVIRONMENT = Environment.fromSystemProperty();
  private static final Target TARGET = Target.fromSystemProperty();
  private static final FrameworkConfig CONFIG = load();

  private ConfigManager() {}

  private static FrameworkConfig load() {
    ConfigFactory.setProperty("env", ENVIRONMENT.fileName());
    return ConfigFactory.create(FrameworkConfig.class, System.getProperties());
  }

  public static FrameworkConfig config() {
    return CONFIG;
  }

  public static Environment environment() {
    return ENVIRONMENT;
  }

  public static Target target() {
    return TARGET;
  }

  /** The base URL the suite is actually hitting: property override first, target default second. */
  public static String baseUrl() {
    String override =
        TARGET == Target.WITH_BUGS ? CONFIG.apiWithBugsBaseUrl() : CONFIG.apiBaseUrl();
    return override == null || override.isBlank() ? TARGET.defaultBaseUrl() : override.strip();
  }
}
