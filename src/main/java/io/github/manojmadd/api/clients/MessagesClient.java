package io.github.manojmadd.api.clients;

import io.github.manojmadd.api.models.ContactRequest;
import io.restassured.response.Response;
import java.util.Map;

/** Contact-form messages under /messages. */
public class MessagesClient extends BaseClient {
  public MessagesClient() {
    super();
  }

  public MessagesClient(String token) {
    super(token);
  }

  public Response send(ContactRequest message) {
    return given().body(message).post("/messages");
  }

  public Response list(int page) {
    return given().queryParam("page", page).get("/messages");
  }

  public Response get(String messageId) {
    return given().pathParam("id", messageId).get("/messages/{id}");
  }

  public Response reply(String messageId, String text) {
    return given()
        .pathParam("id", messageId)
        .body(Map.of("message", text))
        .post("/messages/{id}/reply");
  }

  public Response setStatus(String messageId, String status) {
    return given()
        .pathParam("id", messageId)
        .body(Map.of("status", status))
        .put("/messages/{id}/status");
  }
}
