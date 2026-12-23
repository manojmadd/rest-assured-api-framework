package io.github.manojmadd.api.tests.auth;

import static io.restassured.module.jsv.JsonSchemaValidator.matchesJsonSchemaInClasspath;
import static org.assertj.core.api.Assertions.assertThat;

import io.github.manojmadd.api.auth.Credentials;
import io.github.manojmadd.api.auth.TokenService;
import io.github.manojmadd.api.clients.AuthClient;
import io.github.manojmadd.api.models.LoginResponse;
import io.github.manojmadd.api.models.UserResponse;
import io.github.manojmadd.api.support.BaseApiTest;
import io.github.manojmadd.api.support.TestUsers;
import java.util.Map;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

/**
 * POST /users/login and the token lifecycle. Every negative case uses a user registered for this
 * class, never the shared demo customer: three wrong passwords lock an account for an hour.
 */
public class LoginTests extends BaseApiTest {
  private final AuthClient auth = new AuthClient();
  private TestUsers.Registered user;

  @BeforeClass(alwaysRun = true)
  public void registerUser() {
    user = TestUsers.freshCustomer();
  }

  @Test(
      groups = {"smoke", "regression", "auth"},
      description = "Correct credentials return a bearer JWT that /users/me accepts")
  public void loginReturnsUsableToken() {
    LoginResponse login =
        auth.login(user.credentials())
            .then()
            .statusCode(200)
            .body(matchesJsonSchemaInClasspath("schemas/login.json"))
            .extract()
            .as(LoginResponse.class);
    UserResponse me =
        new AuthClient(login.accessToken())
            .me()
            .then()
            .statusCode(200)
            .extract()
            .as(UserResponse.class);
    assertThat(me.email()).isEqualTo(user.request().email());
    assertThat(me.id()).isEqualTo(user.id());
  }

  @Test(
      groups = {"regression", "auth"},
      description = "A wrong password is refused with 401 and no token")
  public void wrongPasswordIsUnauthorized() {
    auth.login(new Credentials(user.request().email(), "Wrong-" + user.request().password()))
        .then()
        .statusCode(401)
        .body(matchesJsonSchemaInClasspath("schemas/error.json"))
        .body("access_token", org.hamcrest.Matchers.nullValue());
  }

  @Test(
      groups = {"regression", "auth"},
      description = "An unknown email is refused with 401, same message as a wrong password")
  public void unknownEmailIsUnauthorized() {
    String wrongPassword =
        auth.login(new Credentials(user.request().email(), "Nope-12345!"))
            .then()
            .statusCode(401)
            .extract()
            .path("message");
    String unknownUser =
        auth.login(new Credentials("nobody." + user.request().email(), "Nope-12345!"))
            .then()
            .statusCode(401)
            .extract()
            .path("message");
    assertThat(unknownUser).as("no account enumeration").isEqualTo(wrongPassword);
  }

  @Test(
      groups = {"regression", "auth"},
      description = "A login body without a password is a 422 validation error, not a 401")
  public void missingPasswordIsValidationError() {
    auth.login(Map.of("email", user.request().email()))
        .then()
        .statusCode(422)
        .body("errors.password", org.hamcrest.Matchers.notNullValue());
  }

  @Test(
      groups = {"regression", "auth"},
      description = "/users/me without a token is 401")
  public void meWithoutTokenIsUnauthorized() {
    auth.me().then().statusCode(401).body("message", org.hamcrest.Matchers.equalTo("Unauthorized"));
  }

  @Test(
      groups = {"regression", "auth"},
      description = "A forged token is 401")
  public void tamperedTokenIsUnauthorized() {
    String token = TokenService.tokenFor(user.credentials());
    String tampered = token.substring(0, token.length() - 4) + "abcd";
    new AuthClient(tampered).me().then().statusCode(401);
  }

  @Test(
      groups = {"regression", "auth"},
      description = "Refresh returns a different token that still identifies the same user")
  public void refreshIssuesNewToken() {
    String first =
        auth.login(user.credentials()).then().statusCode(200).extract().path("access_token");
    LoginResponse refreshed =
        new AuthClient(first).refresh().then().statusCode(200).extract().as(LoginResponse.class);
    assertThat(refreshed.accessToken()).isNotEqualTo(first);
    new AuthClient(refreshed.accessToken())
        .me()
        .then()
        .statusCode(200)
        .body("email", org.hamcrest.Matchers.equalTo(user.request().email()));
  }

  @Test(
      groups = {"regression", "auth"},
      description = "After logout the same token is rejected")
  public void logoutInvalidatesToken() {
    TestUsers.Registered own = TestUsers.freshCustomer();
    String token =
        auth.login(own.credentials()).then().statusCode(200).extract().path("access_token");
    new AuthClient(token).logout().then().statusCode(200);
    new AuthClient(token).me().then().statusCode(401);
  }

  @Test(
      groups = {"regression", "auth"},
      description = "Forgot-password for a registered email is accepted")
  public void forgotPasswordIsAccepted() {
    auth.forgotPassword(user.request().email())
        .then()
        .statusCode(200)
        .body("success", org.hamcrest.Matchers.equalTo(true));
  }

  @Test(
      groups = {"regression", "auth"},
      description = "A customer can change the password and log in only with the new one")
  public void changePasswordTakesEffect() {
    TestUsers.Registered own = TestUsers.freshCustomer();
    String next = io.github.manojmadd.api.data.Passwords.strong();
    new AuthClient(own.token())
        .changePassword(own.request().password(), next)
        .then()
        .statusCode(200)
        .body("success", org.hamcrest.Matchers.equalTo(true));
    auth.login(own.credentials()).then().statusCode(401);
    auth.login(new Credentials(own.request().email(), next)).then().statusCode(200);
  }
}
