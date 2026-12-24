package io.github.manojmadd.api.tests.auth;

import static io.restassured.module.jsv.JsonSchemaValidator.matchesJsonSchemaInClasspath;
import static org.assertj.core.api.Assertions.assertThat;

import io.github.manojmadd.api.auth.Credentials;
import io.github.manojmadd.api.clients.AuthClient;
import io.github.manojmadd.api.data.Passwords;
import io.github.manojmadd.api.models.LoginResponse;
import io.github.manojmadd.api.models.UserResponse;
import io.github.manojmadd.api.support.BaseApiTest;
import io.github.manojmadd.api.support.TestUsers;
import java.util.Map;
import org.hamcrest.Matchers;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

/**
 * POST /users/login and the token lifecycle. Three wrong passwords lock an account for an hour and
 * the methods of this class run in parallel, so every test that sends a wrong password registers
 * its own user; only the positive tests share the class user.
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
    TestUsers.Registered own = TestUsers.freshCustomer();
    auth.login(new Credentials(own.request().email(), "Wrong-" + own.request().password()))
        .then()
        .statusCode(401)
        .body(matchesJsonSchemaInClasspath("schemas/error.json"))
        .body("access_token", Matchers.nullValue());
  }

  @Test(
      groups = {"regression", "auth"},
      description = "An unknown email is refused with 401, same answer as a wrong password")
  public void unknownEmailIsUnauthorized() {
    TestUsers.Registered own = TestUsers.freshCustomer();
    String wrongPassword =
        auth.login(new Credentials(own.request().email(), "Nope-12345!"))
            .then()
            .statusCode(401)
            .extract()
            .asString();
    String unknownUser =
        auth.login(new Credentials("nobody." + own.request().email(), "Nope-12345!"))
            .then()
            .statusCode(401)
            .extract()
            .asString();
    assertThat(unknownUser).as("no account enumeration").isEqualTo(wrongPassword);
  }

  @Test(
      groups = {"regression", "auth"},
      description =
          "After three wrong passwords the account is locked (423) even for the right one")
  public void threeWrongPasswordsLockTheAccount() {
    TestUsers.Registered own = TestUsers.freshCustomer();
    for (int i = 0; i < 3; i++) {
      auth.login(new Credentials(own.request().email(), "Wrong-" + i + "-Aa1!"))
          .then()
          .statusCode(Matchers.anyOf(Matchers.is(401), Matchers.is(423)));
    }
    auth.login(own.credentials())
        .then()
        .statusCode(423)
        .body(matchesJsonSchemaInClasspath("schemas/error.json"));
  }

  @Test(
      groups = {"regression", "auth"},
      description = "A login body without a password is refused with 401 and no token")
  public void missingPasswordIsUnauthorized() {
    auth.login(Map.of("email", user.request().email()))
        .then()
        .statusCode(401)
        .body("access_token", Matchers.nullValue());
  }

  @Test(
      groups = {"regression", "auth"},
      description = "/users/me without a token is 401")
  public void meWithoutTokenIsUnauthorized() {
    auth.me().then().statusCode(401).body("message", Matchers.equalTo("Unauthorized"));
  }

  @Test(
      groups = {"regression", "auth"},
      description = "A forged token is 401")
  public void tamperedTokenIsUnauthorized() {
    String token = user.token();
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
        .body("email", Matchers.equalTo(user.request().email()));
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
      description = "Forgot-password for a registered email is accepted (and resets the password)")
  public void forgotPasswordIsAccepted() {
    // the demo resets the password on this call, so it must not touch the shared class user
    TestUsers.Registered own = TestUsers.freshCustomer();
    auth.forgotPassword(own.request().email())
        .then()
        .statusCode(200)
        .body("success", Matchers.equalTo(true));
  }

  @Test(
      groups = {"regression", "auth"},
      description = "A customer can change the password and log in only with the new one")
  public void changePasswordTakesEffect() {
    TestUsers.Registered own = TestUsers.freshCustomer();
    String next = Passwords.strong();
    new AuthClient(own.token())
        .changePassword(own.request().password(), next)
        .then()
        .statusCode(200)
        .body("success", Matchers.equalTo(true));
    auth.login(own.credentials()).then().statusCode(401);
    auth.login(new Credentials(own.request().email(), next)).then().statusCode(200);
  }
}
