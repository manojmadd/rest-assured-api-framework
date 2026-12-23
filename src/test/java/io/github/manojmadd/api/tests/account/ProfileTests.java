package io.github.manojmadd.api.tests.account;

import static io.restassured.module.jsv.JsonSchemaValidator.matchesJsonSchemaInClasspath;
import static org.assertj.core.api.Assertions.assertThat;

import io.github.manojmadd.api.clients.AuthClient;
import io.github.manojmadd.api.clients.UsersClient;
import io.github.manojmadd.api.models.UserResponse;
import io.github.manojmadd.api.support.BaseApiTest;
import io.github.manojmadd.api.support.TestUsers;
import java.util.Map;
import org.hamcrest.Matchers;
import org.testng.annotations.Test;

/** /users/me and the customer-side profile edits. */
public class ProfileTests extends BaseApiTest {

  @Test(
      groups = {"regression", "account"},
      description = "/users/me returns the registered profile without the password")
  public void meReturnsOwnProfile() {
    TestUsers.Registered customer = TestUsers.freshCustomer();
    UserResponse me =
        new AuthClient(customer.token())
            .me()
            .then()
            .statusCode(200)
            .body(matchesJsonSchemaInClasspath("schemas/user.json"))
            .extract()
            .as(UserResponse.class);
    assertThat(me.id()).isEqualTo(customer.id());
    assertThat(me.address().postalCode()).isEqualTo(customer.request().address().postalCode());
    assertThat(me.totpEnabled()).isFalse();
  }

  @Test(
      groups = {"regression", "account"},
      description = "A customer can update own phone number through PATCH /users/{id}")
  public void customerUpdatesOwnPhone() {
    TestUsers.Registered customer = TestUsers.freshCustomer();
    new UsersClient(customer.token())
        .patch(customer.id(), Map.of("phone", "0123456789"))
        .then()
        .statusCode(200)
        .body("success", Matchers.equalTo(true));
    UserResponse me =
        new AuthClient(customer.token())
            .me()
            .then()
            .statusCode(200)
            .extract()
            .as(UserResponse.class);
    assertThat(me.phone()).isEqualTo("0123456789");
  }

  @Test(
      groups = {"regression", "account", "security"},
      description = "A customer cannot read or edit another customer's profile")
  public void customerCannotTouchOtherProfiles() {
    TestUsers.Registered a = TestUsers.freshCustomer();
    TestUsers.Registered b = TestUsers.freshCustomer();
    UsersClient asA = new UsersClient(a.token());
    asA.get(b.id()).then().statusCode(Matchers.anyOf(Matchers.is(403), Matchers.is(404)));
    asA.patch(b.id(), Map.of("phone", "0000000000"))
        .then()
        .statusCode(Matchers.anyOf(Matchers.is(403), Matchers.is(404)));
    asA.list(1).then().statusCode(403);
  }
}
