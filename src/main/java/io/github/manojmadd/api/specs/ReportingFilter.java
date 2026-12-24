package io.github.manojmadd.api.specs;

import io.github.manojmadd.api.reporting.ApiCallLog;
import io.github.manojmadd.api.reporting.StepLogger;
import io.restassured.filter.Filter;
import io.restassured.filter.FilterContext;
import io.restassured.response.Response;
import io.restassured.specification.FilterableRequestSpecification;
import io.restassured.specification.FilterableResponseSpecification;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Records every exchange: one line in the log and the Extent step list, the full request/response
 * text in the thread's {@link ApiCallLog}. Authorization headers are masked so a report can be
 * shared without leaking a token.
 */
public class ReportingFilter implements Filter {
  private static final Logger LOG = LogManager.getLogger("http");
  private static final int BODY_LIMIT = 4000;

  @Override
  public Response filter(
      FilterableRequestSpecification request,
      FilterableResponseSpecification responseSpec,
      FilterContext ctx) {
    long start = System.nanoTime();
    Response response = send(request, responseSpec, ctx);
    long millis = (System.nanoTime() - start) / 1_000_000;
    String requestText = renderRequest(request);
    String responseText = renderResponse(response);
    ApiCallLog.push(
        new ApiCallLog.Entry(
            request.getMethod(),
            request.getURI(),
            response.statusCode(),
            millis,
            requestText,
            responseText));
    String line =
        request.getMethod()
            + " "
            + request.getURI()
            + " -> "
            + response.statusCode()
            + " ("
            + millis
            + " ms)";
    LOG.info(line);
    StepLogger.info(line);
    return response;
  }

  /**
   * One retry for a request that never reached the server. Under parallel load the API closes idle
   * keep-alive connections, and the JDK client reports a request on such a socket as "header parser
   * received no bytes": the bytes were never processed, so resending is safe for any verb.
   */
  private static Response send(
      FilterableRequestSpecification request,
      FilterableResponseSpecification responseSpec,
      FilterContext ctx) {
    try {
      return ctx.next(request, responseSpec);
    } catch (RuntimeException e) {
      if (isStaleConnection(e)) {
        LOG.warn(
            "Stale connection on {} {}, resending once", request.getMethod(), request.getURI());
        return ctx.next(request, responseSpec);
      }
      throw e;
    }
  }

  private static boolean isStaleConnection(Throwable e) {
    for (Throwable t = e; t != null; t = t.getCause()) {
      String msg = String.valueOf(t.getMessage());
      if (msg.contains("header parser received no bytes") || msg.contains("Connection reset")) {
        return true;
      }
    }
    return false;
  }

  private static String renderRequest(FilterableRequestSpecification request) {
    StringBuilder sb = new StringBuilder();
    request
        .getHeaders()
        .forEach(h ->
            sb.append(h.getName())
                .append(": ")
                .append("Authorization".equalsIgnoreCase(h.getName()) ? "Bearer ***" : h.getValue())
                .append('\n'));
    Object body = request.getBody();
    if (body != null) {
      sb.append('\n').append(truncate(String.valueOf(body)));
    }
    return sb.toString();
  }

  private static String renderResponse(Response response) {
    String body = response.asString();
    return truncate(body == null ? "" : body);
  }

  private static String truncate(String text) {
    return text.length() > BODY_LIMIT ? text.substring(0, BODY_LIMIT) + "\n... (truncated)" : text;
  }
}
