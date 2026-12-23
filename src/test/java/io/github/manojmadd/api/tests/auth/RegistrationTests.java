package io.github.manojmadd.api.tests.auth;

import static io.restassured.module.jsv.JsonSchemaValidator.matchesJsonSchemaInClasspath;
import static org.assertj.core.api.Assertions.assertThat;

import io.github.manojmadd.api.clients.AuthClient;
import io.github.manojmadd.api.data.UserBuilder;
import io.github.manojmadd.api.models.ApiError;
import io.github.manojmadd.api.models.UserRequest;
import io.github.manojmadd.api.models.UserResponse;
import io.github.manojmadd.api.support.BaseApiTest;
import io.github.manojmadd.api.support.TestUsers;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

/** POST /users/register: the account a patient creates before ordering. */
public class RegistrationTests extends BaseApiTest {
  private final AuthClient auth = new AuthClient();

  @Test(
      groups = {"smoke", "regression", "auth"},
      description = "A valid registration answers 201 with the stored profile and no password")
  public void registersNewCustomer() {
    UserRequest request = UserBuilder.aUser().build();
    UserResponse created =
        auth.register(request)
            .then()
            .statusCode(201)
            .body(matchesJsonSchemaInClasspath("schemas/user.json"))
            .extract()
            .as(UserResponse.class);
    assertThat(created.email()).isEqualTo(request.email());
    assertThat(created.firstName()).isEqualTo(request.firstName());
    assertThat(created.address().city()).isEqualTo(request.address().city());
    assertThat(created.id()).isNotBlank();
  }

  @Test(
      groups = {"regression", "auth"},
      description = "Registering the same email twice is rejected with 422 on the email field")
  public void rejectsDuplicateEmail() {
    TestUsers.Registered first = TestUsers.freshCustomer();
    UserRequest again = UserBuilder.aUser().email(first.request().email()).build();
    ApiError error = auth.register(again).then().statusCode(422).extract().as(ApiError.class);
    assertThat(error.reasonsFor("email")).isNotEmpty();
  }

  @DataProvider
  public Object[][] weakPasswords() {
    return new Object[][] {
      {"short", "Ab1!"},
      {"no digit or symbol", "Onlyletterspassword"},
      {"breached / common", "Password123!"}
    };
  }

  @Test(
      groups = {"regression", "auth"},
      dataProvider = "weakPasswords",
      description = "Weak or breached passwords are rejected with 422 on the password field")
  public void rejectsWeakPassword(String label, String password) {
    UserRequest request = UserBuilder.aUser().password(password).build();
    ApiError error = auth.register(request).then().statusCode(422).extract().as(ApiError.class);
    assertThat(error.reasonsFor("password")).as(label).isNotEmpty();
  }

  @Test(
      groups = {"regression", "auth"},
      description = "Missing mandatory fields are each reported in one 422 response")
  public void reportsAllMissingFields() {
    UserRequest request =
        UserBuilder.aUser().firstName("").lastName("").email("not-an-email").build();
    ApiError error = auth.register(request).then().statusCode(422).extract().as(ApiError.class);
    assertThat(error.errors()).containsKeys("first_name", "last_name", "email");
  }
}
