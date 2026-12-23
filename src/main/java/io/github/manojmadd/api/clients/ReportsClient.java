package io.github.manojmadd.api.clients;

import io.restassured.response.Response;

/** Admin dashboards under /reports. */
public class ReportsClient extends BaseClient {
  public ReportsClient(String token) {
    super(token);
  }

  public Response get(String reportName) {
    return given().pathParam("name", reportName).get("/reports/{name}");
  }
}
