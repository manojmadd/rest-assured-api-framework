package io.github.manojmadd.api.auth;

import io.github.manojmadd.api.clients.AuthClient;
import io.github.manojmadd.api.config.ConfigManager;
import io.github.manojmadd.api.models.LoginResponse;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Hands out bearer tokens and hides their short life. The API issues 5-minute JWTs, so a token is
 * cached per account and replaced once it is older than {@link #REUSE_FOR}; a parallel suite then
 * logs in once per account, not once per test. The shared demo accounts lock after three wrong
 * passwords, so this class never retries a failed login.
 */
public final class TokenService {
  private static final Logger LOG = LogManager.getLogger(TokenService.class);
  private static final Duration REUSE_FOR = Duration.ofMinutes(3);
  private static final Map<String, Cached> CACHE = new ConcurrentHashMap<>();

  private record Cached(String token, Instant issuedAt) {
    boolean fresh() {
      return Duration.between(issuedAt, Instant.now()).compareTo(REUSE_FOR) < 0;
    }
  }

  private TokenService() {}

  /** A token for the account, from cache when it is still fresh. */
  public static String tokenFor(Credentials credentials) {
    Cached cached =
        CACHE.compute(
            credentials.email(),
            (email, existing) ->
                existing != null && existing.fresh() ? existing : login(credentials));
    return cached.token();
  }

  /** Forget a cached token (after logout, or when a test invalidated it on purpose). */
  public static void evict(String email) {
    CACHE.remove(email);
  }

  public static Credentials customer() {
    return new Credentials(
        ConfigManager.config().customerEmail(), ConfigManager.config().customerPassword());
  }

  public static Credentials admin() {
    return new Credentials(
        ConfigManager.config().adminEmail(), ConfigManager.config().adminPassword());
  }

  private static Cached login(Credentials credentials) {
    LOG.debug("Logging in as {}", credentials.email());
    LoginResponse login =
        new AuthClient()
            .login(credentials)
            .then()
            .statusCode(200)
            .extract()
            .as(LoginResponse.class);
    return new Cached(login.accessToken(), Instant.now());
  }
}
