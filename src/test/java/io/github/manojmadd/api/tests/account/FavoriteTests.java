package io.github.manojmadd.api.tests.account;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.manojmadd.api.clients.FavoritesClient;
import io.github.manojmadd.api.models.FavoriteResponse;
import io.github.manojmadd.api.models.ProductResponse;
import io.github.manojmadd.api.support.BaseApiTest;
import io.github.manojmadd.api.support.Catalogue;
import io.github.manojmadd.api.support.TestUsers;
import java.util.List;
import org.hamcrest.Matchers;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

/** /favorites: a patient's saved medicines; strictly per account. */
public class FavoriteTests extends BaseApiTest {
  private TestUsers.Registered customer;
  private FavoritesClient favorites;

  @BeforeClass(alwaysRun = true)
  public void registerCustomer() {
    customer = TestUsers.freshCustomer();
    favorites = new FavoritesClient(customer.token());
  }

  @Test(
      groups = {"regression", "account"},
      description = "Adding a favorite lists it with the product embedded, and deleting removes it")
  public void addsListsAndDeletesFavorite() {
    ProductResponse product = Catalogue.anyInStockProduct();
    FavoriteResponse created =
        favorites.add(product.id()).then().statusCode(201).extract().as(FavoriteResponse.class);
    assertThat(created.productId()).isEqualTo(product.id());
    List<FavoriteResponse> all =
        favorites
            .list()
            .then()
            .statusCode(200)
            .extract()
            .jsonPath()
            .getList("", FavoriteResponse.class);
    assertThat(all).extracting(FavoriteResponse::productId).contains(product.id());
    assertThat(all)
        .filteredOn(f -> f.productId().equals(product.id()))
        .allSatisfy(f -> assertThat(f.product().name()).isEqualTo(product.name()));
    favorites.delete(created.id()).then().statusCode(204);
    favorites.get(created.id()).then().statusCode(404);
  }

  @Test(
      groups = {"regression", "account"},
      description = "The same product cannot be favourited twice (409 Conflict)")
  public void rejectsDuplicateFavorite() {
    ProductResponse product = Catalogue.anyInStockProduct();
    TestUsers.Registered own = TestUsers.freshCustomer();
    FavoritesClient mine = new FavoritesClient(own.token());
    mine.add(product.id()).then().statusCode(201);
    mine.add(product.id())
        .then()
        .statusCode(409)
        .body("message", Matchers.not(Matchers.blankString()));
  }

  @Test(
      groups = {"regression", "account", "security"},
      description = "Favorites are private: another customer's list does not show mine")
  public void favoritesListIsPerAccount() {
    ProductResponse product = Catalogue.anyInStockProduct();
    String id = favorites.add(product.id()).then().statusCode(201).extract().path("id");
    TestUsers.Registered other = TestUsers.freshCustomer();
    List<FavoriteResponse> list =
        new FavoritesClient(other.token())
            .list()
            .then()
            .statusCode(200)
            .extract()
            .jsonPath()
            .getList("", FavoriteResponse.class);
    assertThat(list).extracting(FavoriteResponse::id).doesNotContain(id);
  }

  @Test(
      groups = {"known-gap", "account", "security"},
      description =
          "KNOWN GAP: another customer's favorite is readable by id (expected 403/404, API 200)")
  public void otherCustomersFavoriteIsNotReadable() {
    ProductResponse product = Catalogue.anyInStockProduct();
    String id = favorites.add(product.id()).then().statusCode(201).extract().path("id");
    TestUsers.Registered other = TestUsers.freshCustomer();
    new FavoritesClient(other.token())
        .get(id)
        .then()
        .statusCode(Matchers.anyOf(Matchers.is(403), Matchers.is(404)));
  }

  @Test(
      groups = {"regression", "account"},
      description = "Anonymous callers get 401 on every favorites endpoint")
  public void anonymousIsUnauthorized() {
    FavoritesClient anonymous = new FavoritesClient(null);
    anonymous.list().then().statusCode(401);
    anonymous.add(Catalogue.anyInStockProduct().id()).then().statusCode(401);
  }
}
