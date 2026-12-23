package io.github.manojmadd.api.reporting;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Writes a step to both the Log4j log and the current Extent test, so the HTML report reads like a
 * narrative without clients knowing about Extent.
 */
public final class StepLogger {
  private static final Logger LOG = LogManager.getLogger("steps");

  private StepLogger() {}

  public static void info(String step) {
    LOG.info(step);
    if (ExtentTestManager.isActive()) {
      ExtentTestManager.get().info(step);
    }
  }

  public static void pass(String step) {
    LOG.info("PASS {}", step);
    if (ExtentTestManager.isActive()) {
      ExtentTestManager.get().pass(step);
    }
  }

  public static void warn(String step) {
    LOG.warn(step);
    if (ExtentTestManager.isActive()) {
      ExtentTestManager.get().warning(step);
    }
  }
}
