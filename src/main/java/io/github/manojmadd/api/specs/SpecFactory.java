package io.github.manojmadd.api.specs;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import io.github.manojmadd.api.config.ConfigManager;
import io.github.manojmadd.api.config.FrameworkConfig;
import io.restassured.RestAssured;
import io.restassured.builder.RequestSpecBuilder;
import io.restassured.builder.ResponseSpecBuilder;
import io.restassured.config.HttpClientConfig;
import io.restassured.config.ObjectMapperConfig;
import io.restassured.config.RestAssuredConfig;
import io.restassured.http.ContentType;
import io.restassured.mapper.ObjectMapperType;
import io.restassured.specification.RequestSpecification;
import io.restassured.specification.ResponseSpecification;
import java.time.Duration;
import java.util.concurrent.TimeUnit;
import org.hamcrest.Matchers;

/**
 * Builds the request and response specifications every client starts from. Tests never call
 * RestAssured.given() themselves: the base URL, JSON headers, timeouts, Jackson snake_case mapping
 * and the reporting filter are decided here once.
 */
public final class SpecFactory {
  private static final RestAssuredConfig CONFIG = buildConfig();

  static {
    // The JDK HttpClient keeps idle connections for 20 minutes by default; the API closes them
    // much sooner, and a request on a half-closed socket fails with "header parser received no
    // bytes". Dropping idle connections after 2 seconds avoids that under parallel load.
    System.setProperty("jdk.httpclient.keepalive.timeout", "2");
    // "Connection" is a restricted header for the JDK client; allowing it lets every request ask
    // the server to close the socket, so no pooled connection can go stale between calls.
    System.setProperty("jdk.httpclient.allowRestrictedHeaders", "connection");
    // REST Assured 7 resolves the object mapper from the global config when a response is
    // deserialised, so the snake_case mapper must be installed globally, not only on the spec.
    RestAssured.config = CONFIG;
  }

  private SpecFactory() {}

  /** Jackson mapper shared by REST Assured (de)serialisation and the data loaders. */
  public static ObjectMapper objectMapper() {
    return new ObjectMapper()
        .setPropertyNamingStrategy(PropertyNamingStrategies.SNAKE_CASE)
        .setSerializationInclusion(JsonInclude.Include.NON_NULL)
        .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
  }

  private static RestAssuredConfig buildConfig() {
    FrameworkConfig cfg = ConfigManager.config();
    return RestAssuredConfig.config()
        .objectMapperConfig(
            ObjectMapperConfig.objectMapperConfig()
                .defaultObjectMapperType(ObjectMapperType.JACKSON_2)
                .jackson2ObjectMapperFactory((type, charset) -> objectMapper()))
        .httpClient(
            HttpClientConfig.httpClientConfig()
                .connectTimeout(Duration.ofMillis(cfg.connectTimeoutMs()))
                .readTimeout(Duration.ofMillis(cfg.readTimeoutMs())));
  }

  /** Anonymous JSON request against the configured target. */
  public static RequestSpecification anonymous() {
    return anonymous(ConfigManager.baseUrl());
  }

  /** Anonymous JSON request against an explicit base URL (used for the WireMock gateway). */
  public static RequestSpecification anonymous(String baseUrl) {
    return new RequestSpecBuilder()
        .setBaseUri(baseUrl)
        .setContentType(ContentType.JSON)
        .setAccept(ContentType.JSON)
        .addHeader("Connection", "close")
        .setConfig(CONFIG)
        .addFilter(new ReportingFilter())
        .build();
  }

  /**
   * Anonymous JSON request against an explicit base URL with its own read timeout; the gateway
   * client uses a short one because a payment step must fail fast rather than hang a checkout.
   */
  public static RequestSpecification anonymous(String baseUrl, Duration readTimeout) {
    RestAssuredConfig config =
        CONFIG.httpClient(
            HttpClientConfig.httpClientConfig()
                .connectTimeout(Duration.ofMillis(ConfigManager.config().connectTimeoutMs()))
                .readTimeout(readTimeout));
    return new RequestSpecBuilder()
        .setBaseUri(baseUrl)
        .setContentType(ContentType.JSON)
        .setAccept(ContentType.JSON)
        .addHeader("Connection", "close")
        .setConfig(config)
        .addFilter(new ReportingFilter())
        .build();
  }

  /** Same as {@link #anonymous()} plus a bearer token. */
  public static RequestSpecification bearer(String token) {
    return new RequestSpecBuilder()
        .addRequestSpecification(anonymous())
        .addHeader("Authorization", "Bearer " + token)
        .build();
  }

  public static ResponseSpecification status(int code) {
    return new ResponseSpecBuilder().expectStatusCode(code).build();
  }

  public static ResponseSpecification okJson() {
    return new ResponseSpecBuilder()
        .expectStatusCode(200)
        .expectContentType(ContentType.JSON)
        .build();
  }

  /** 200 JSON within the read SLA from config. */
  public static ResponseSpecification okWithinReadSla() {
    return new ResponseSpecBuilder()
        .expectStatusCode(200)
        .expectContentType(ContentType.JSON)
        .expectResponseTime(
            Matchers.lessThan(ConfigManager.config().readSlaMs()), TimeUnit.MILLISECONDS)
        .build();
  }

  /** Static entry point used by clients; kept here so RestAssured is imported in one place. */
  public static RequestSpecification given(RequestSpecification spec) {
    return RestAssured.given().spec(spec);
  }
}
