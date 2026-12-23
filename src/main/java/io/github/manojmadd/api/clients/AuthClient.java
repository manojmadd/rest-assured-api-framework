package io.github.manojmadd.api.clients;

import io.github.manojmadd.api.auth.Credentials;
import io.github.manojmadd.api.models.LoginRequest;
import io.github.manojmadd.api.models.UserRequest;
import io.restassured.response.Response;
import java.util.Map;

/** Account endpoints under /users that do not need an admin. */
public class AuthClient extends BaseClient {
  public AuthClient() {
    super();
  }

  public AuthClient(String token) {
    super(token);
  }

  public Response register(UserRequest user) {
    return given().body(user).post("/users/register");
  }

  public Response login(Credentials credentials) {
    return given()
        .body(new LoginRequest(credentials.email(), credentials.password()))
        .post("/users/login");
  }

  /** Raw login for malformed-body tests. */
  public Response login(Map<String, Object> body) {
    return given().body(body).post("/users/login");
  }

  public Response me() {
    return given().get("/users/me");
  }

  public Response logout() {
    return given().get("/users/logout");
  }

  public Response refresh() {
    return given().get("/users/refresh");
  }

  public Response forgotPassword(String email) {
    return given().body(Map.of("email", email)).post("/users/forgot-password");
  }

  public Response changePassword(String current, String next) {
    return given()
        .body(
            Map.of(
                "current_password", current,
                "new_password", next,
                "new_password_confirmation", next))
        .post("/users/change-password");
  }
}
