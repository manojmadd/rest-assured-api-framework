package io.github.manojmadd.api.clients;

import io.restassured.response.Response;
import java.util.Map;

/** Admin-only user management under /users. */
public class UsersClient extends BaseClient {
  public UsersClient(String token) {
    super(token);
  }

  public Response list(int page) {
    return given().queryParam("page", page).get("/users");
  }

  public Response search(String query) {
    return given().queryParam("q", query).get("/users/search");
  }

  public Response get(String userId) {
    return given().pathParam("id", userId).get("/users/{id}");
  }

  public Response patch(String userId, Map<String, Object> fields) {
    return given().pathParam("id", userId).body(fields).patch("/users/{id}");
  }

  public Response delete(String userId) {
    return given().pathParam("id", userId).delete("/users/{id}");
  }
}
