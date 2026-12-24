package io.github.manojmadd.api.reporting;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.testng.IRetryAnalyzer;
import org.testng.ITestResult;

/**
 * Re-runs a failed test up to -Dretry times (default 0 locally, CI sets 1). A retried failure is
 * reported by TestNG as SKIPPED with the retry flag, which the listener labels "retried" so a flaky
 * pass is visible in the report instead of being hidden. Retries are a diagnostic, not a fix. Each
 * retry is preceded by a short pause so a transient outage (the demo re-seeds hourly) has passed.
 */
public class RetryAnalyzer implements IRetryAnalyzer {
  private static final Logger LOG = LogManager.getLogger(RetryAnalyzer.class);
  private static final int MAX_RETRIES = Integer.getInteger("retry", 0);
  private int attempt = 0;

  @Override
  public boolean retry(ITestResult result) {
    if (attempt < MAX_RETRIES) {
      attempt++;
      LOG.warn(
          "Retry {}/{} for {} ({})",
          attempt,
          MAX_RETRIES,
          result.getName(),
          result.getThrowable() == null ? "" : result.getThrowable().getMessage());
      // A failure caused by the hourly re-seed clears within seconds; an immediate retry would
      // land inside the same window, so the retry waits before it starts.
      EnvironmentGate.pause();
      return true;
    }
    return false;
  }

  public static int maxRetries() {
    return MAX_RETRIES;
  }
}
