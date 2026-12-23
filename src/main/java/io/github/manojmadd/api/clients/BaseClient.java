package io.github.manojmadd.api.clients;

import io.github.manojmadd.api.specs.SpecFactory;
import io.restassured.specification.RequestSpecification;

/**
 * Parent of every service object. A client is created either anonymous or for a token; its methods
 * wrap exactly one endpoint each and return the raw Response, so a test decides what to assert
 * (status, body, schema, time) while the URL and payload shape live here only once.
 */
public abstract class BaseClient {
  private final RequestSpecification spec;

  protected BaseClient() {
    this.spec = SpecFactory.anonymous();
  }

  protected BaseClient(String token) {
    this.spec = token == null ? SpecFactory.anonymous() : SpecFactory.bearer(token);
  }

  protected RequestSpecification given() {
    return SpecFactory.given(spec);
  }
}
