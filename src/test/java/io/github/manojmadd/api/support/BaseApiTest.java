package io.github.manojmadd.api.support;

import io.github.manojmadd.api.config.ConfigManager;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.testng.annotations.BeforeSuite;

/**
 * Parent of every TestNG test class. There is no per-test HTTP state to open or close (REST Assured
 * is stateless), so this class only logs the resolved configuration once and offers small helpers.
 * Test data such as fresh users is created by the test that needs it, through {@code TestUsers}.
 */
public abstract class BaseApiTest {
  protected static final Logger LOG = LogManager.getLogger(BaseApiTest.class);

  @BeforeSuite(alwaysRun = true)
  public void logConfiguration() {
    LOG.info(
        "Running against {} (env={}, target={})",
        ConfigManager.baseUrl(),
        ConfigManager.environment(),
        ConfigManager.target());
  }
}
