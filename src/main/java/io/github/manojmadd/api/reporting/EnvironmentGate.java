package io.github.manojmadd.api.reporting;

import io.github.manojmadd.api.config.ConfigManager;
import io.github.manojmadd.api.specs.SpecFactory;
import io.restassured.response.Response;
import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.TimeUnit;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Waits for the API to be ready before any test runs. The demo re-seeds its database every hour and
 * answers 500 on every route for a few seconds while it does; a suite that starts inside that
 * window fails on fixtures, not on the product. Two cheap probes, one read and one write, must both
 * answer below 500 before the suite starts.
 */
public final class EnvironmentGate {
  private static final Logger LOG = LogManager.getLogger(EnvironmentGate.class);
  private static final Duration MAX_WAIT = Duration.ofSeconds(90);
  private static final long PAUSE_SECONDS = 5;

  private EnvironmentGate() {}

  public static void awaitReady() {
    Instant deadline = Instant.now().plus(MAX_WAIT);
    int attempt = 0;
    while (true) {
      attempt++;
      int status = probe("/status");
      int carts = status < 500 ? probeWrite() : status;
      if (status < 500 && carts < 500) {
        if (attempt > 1) {
          LOG.warn("API ready after {} attempts", attempt);
        }
        return;
      }
      if (Instant.now().isAfter(deadline)) {
        throw new IllegalStateException(
            "API still answering 5xx after "
                + MAX_WAIT.toSeconds()
                + " s: "
                + ConfigManager.baseUrl());
      }
      LOG.warn("API not ready (status {} / carts {}), waiting {} s", status, carts, PAUSE_SECONDS);
      pause();
    }
  }

  private static int probe(String path) {
    try {
      Response response = SpecFactory.given(SpecFactory.anonymous()).get(path);
      return response.statusCode();
    } catch (RuntimeException e) {
      LOG.warn("Probe {} failed: {}", path, e.getMessage());
      return 599;
    }
  }

  private static int probeWrite() {
    try {
      return SpecFactory.given(SpecFactory.anonymous()).post("/carts").statusCode();
    } catch (RuntimeException e) {
      LOG.warn("Probe POST /carts failed: {}", e.getMessage());
      return 599;
    }
  }

  static void pause() {
    try {
      TimeUnit.SECONDS.sleep(PAUSE_SECONDS);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
    }
  }
}
