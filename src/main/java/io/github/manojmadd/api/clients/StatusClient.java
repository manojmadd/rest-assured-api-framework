package io.github.manojmadd.api.clients;

import io.restassured.response.Response;

/** GET /status: the health probe. */
public class StatusClient extends BaseClient {
  public Response status() {
    return given().get("/status");
  }
}
