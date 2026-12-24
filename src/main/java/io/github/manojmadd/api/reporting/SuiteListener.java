package io.github.manojmadd.api.reporting;

import io.github.manojmadd.api.config.ConfigManager;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.testng.ISuite;
import org.testng.ISuiteListener;

/** Suite-level bookkeeping: the report is flushed once at the end and its path logged. */
public class SuiteListener implements ISuiteListener {
  private static final Logger LOG = LogManager.getLogger(SuiteListener.class);

  @Override
  public void onStart(ISuite suite) {
    LOG.info(
        "Suite '{}' starting against {} ({} / {}), retries per test: {}",
        suite.getName(),
        ConfigManager.baseUrl(),
        ConfigManager.environment(),
        ConfigManager.target(),
        RetryAnalyzer.maxRetries());
    // the mock suite never touches the live API and must stay runnable offline
    boolean offlineSuite = suite.getName().toLowerCase().contains("mock");
    if (!offlineSuite && !Boolean.getBoolean("skipEnvironmentGate")) {
      EnvironmentGate.awaitReady();
    }
  }

  @Override
  public void onFinish(ISuite suite) {
    ExtentManager.flush();
    LOG.info(
        "Suite '{}' finished. Extent report: {}",
        suite.getName(),
        ExtentManager.reportFile().toAbsolutePath());
  }
}
