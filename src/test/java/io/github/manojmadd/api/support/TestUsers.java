package io.github.manojmadd.api.support;

import io.github.manojmadd.api.auth.Credentials;
import io.github.manojmadd.api.auth.TokenService;
import io.github.manojmadd.api.clients.AuthClient;
import io.github.manojmadd.api.data.UserBuilder;
import io.github.manojmadd.api.models.UserRequest;
import io.github.manojmadd.api.models.UserResponse;

/**
 * Registers throw-away customers. The shared demo customer locks after three wrong passwords and is
 * used by everyone on the internet, so anything that logs in, changes a profile or orders does it
 * as a user created seconds earlier. The admin account is only ever read with its right password.
 */
public final class TestUsers {
  private TestUsers() {}

  /** A registered customer plus the credentials and a fresh token. */
  public record Registered(UserRequest request, UserResponse response, Credentials credentials) {
    public String token() {
      return TokenService.tokenFor(credentials);
    }

    public String id() {
      return response.id();
    }
  }

  public static Registered freshCustomer() {
    return register(UserBuilder.aUser());
  }

  public static Registered register(UserBuilder builder) {
    UserRequest request = builder.build();
    UserResponse response =
        new AuthClient().register(request).then().statusCode(201).extract().as(UserResponse.class);
    return new Registered(request, response, new Credentials(request.email(), request.password()));
  }

  public static String adminToken() {
    return TokenService.tokenFor(TokenService.admin());
  }
}
