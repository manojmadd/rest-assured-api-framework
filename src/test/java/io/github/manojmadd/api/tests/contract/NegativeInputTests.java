package io.github.manojmadd.api.tests.contract;

import io.github.manojmadd.api.clients.AuthClient;
import io.github.manojmadd.api.clients.ProductsClient;
import io.github.manojmadd.api.specs.SpecFactory;
import io.github.manojmadd.api.support.BaseApiTest;
import io.restassured.http.ContentType;
import java.util.Map;
import org.hamcrest.Matchers;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

/** Hostile or malformed input must come back as a clean 4xx, never a 500 or a leak. */
public class NegativeInputTests extends BaseApiTest {

  @DataProvider
  public Object[][] hostileStrings() {
    return new Object[][] {
      {"sql injection", "' OR 1=1 --"},
      {"script tag", "<script>alert(1)</script>"},
      {"very long", "x".repeat(2000)},
      {"unicode", "💊 दवा ß"}
    };
  }

  @Test(
      groups = {"regression", "security"},
      dataProvider = "hostileStrings",
      description = "Search with hostile input answers 200 with an empty or safe list, never 500")
  public void searchSurvivesHostileInput(String label, String value) {
    new ProductsClient()
        .search(value)
        .then()
        .statusCode(Matchers.anyOf(Matchers.is(200), Matchers.is(422)))
        .body(Matchers.not(Matchers.containsString("SQLSTATE")))
        .body(Matchers.not(Matchers.containsString("Stack trace")));
  }

  @Test(
      groups = {"regression", "security"},
      dataProvider = "hostileStrings",
      description = "Login with hostile email strings is a clean 401/422")
  public void loginSurvivesHostileInput(String label, String value) {
    new AuthClient()
        .login(Map.of("email", value, "password", "irrelevant-1A!"))
        .then()
        .statusCode(Matchers.anyOf(Matchers.is(401), Matchers.is(422)))
        .body(Matchers.not(Matchers.containsString("SQLSTATE")));
  }

  @Test(
      groups = {"regression", "security"},
      description = "A malformed JSON body is 400/422, not 500")
  public void malformedJsonIsBadRequest() {
    SpecFactory.given(SpecFactory.anonymous())
        .contentType(ContentType.JSON)
        .body("{\"email\": \"x@example.com\", ")
        .post("/users/login")
        .then()
        .statusCode(Matchers.anyOf(Matchers.is(400), Matchers.is(422)));
  }

  @Test(
      groups = {"regression", "security"},
      description = "Unsupported HTTP method on a resource is 405")
  public void unsupportedMethodIs405() {
    SpecFactory.given(SpecFactory.anonymous()).delete("/products").then().statusCode(405);
  }

  @Test(
      groups = {"regression", "security"},
      description = "An unknown route is a JSON 404, not an HTML page")
  public void unknownRouteIsJson404() {
    SpecFactory.given(SpecFactory.anonymous())
        .get("/no-such-route")
        .then()
        .statusCode(404)
        .contentType(ContentType.JSON);
  }
}
