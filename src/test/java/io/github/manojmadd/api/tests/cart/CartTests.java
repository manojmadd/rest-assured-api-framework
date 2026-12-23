package io.github.manojmadd.api.tests.cart;

import static io.restassured.module.jsv.JsonSchemaValidator.matchesJsonSchemaInClasspath;
import static org.assertj.core.api.Assertions.assertThat;

import io.github.manojmadd.api.clients.CartClient;
import io.github.manojmadd.api.models.CartItemResponse;
import io.github.manojmadd.api.models.CartResponse;
import io.github.manojmadd.api.models.ProductResponse;
import io.github.manojmadd.api.support.BaseApiTest;
import io.github.manojmadd.api.support.Carts;
import io.github.manojmadd.api.support.Catalogue;
import java.util.List;
import java.util.Map;
import org.hamcrest.Matchers;
import org.testng.annotations.Test;

/** /carts: the basket a patient fills before paying. Anonymous, identified only by its id. */
public class CartTests extends BaseApiTest {
  private final CartClient carts = new CartClient();

  @Test(
      groups = {"smoke", "regression", "cart"},
      description = "A new cart is created with an id and no items")
  public void createsEmptyCart() {
    String id =
        carts
            .create()
            .then()
            .statusCode(201)
            .body("id", Matchers.not(Matchers.blankString()))
            .extract()
            .path("id");
    CartResponse cart =
        carts
            .get(id)
            .then()
            .statusCode(200)
            .body(matchesJsonSchemaInClasspath("schemas/cart.json"))
            .extract()
            .as(CartResponse.class);
    assertThat(cart.cartItems()).isEmpty();
  }

  @Test(
      groups = {"smoke", "regression", "cart"},
      description = "Adding a product stores it with the quantity and the product snapshot")
  public void addsProduct() {
    ProductResponse product = Catalogue.anyInStockProduct();
    String id = Carts.empty();
    carts
        .addItem(id, product.id(), 2)
        .then()
        .statusCode(200)
        .body("result", Matchers.containsString("added"));
    CartResponse cart = Carts.read(id);
    assertThat(cart.cartItems()).hasSize(1);
    CartItemResponse line = cart.cartItems().get(0);
    assertThat(line.productId()).isEqualTo(product.id());
    assertThat(line.quantity()).isEqualTo(2);
    assertThat(line.product().price()).isEqualTo(product.price());
  }

  @Test(
      groups = {"regression", "cart"},
      description = "Adding the same product again merges into one line with the summed quantity")
  public void mergesRepeatedProduct() {
    ProductResponse product = Catalogue.anyInStockProduct();
    String id = Carts.withOneProduct(product, 1);
    carts.addItem(id, product.id(), 2).then().statusCode(200);
    CartResponse cart = Carts.read(id);
    assertThat(cart.cartItems()).hasSize(1);
    assertThat(cart.cartItems().get(0).quantity()).isEqualTo(3);
  }

  @Test(
      groups = {"regression", "cart"},
      description = "Two different products become two lines")
  public void holdsSeveralProducts() {
    List<ProductResponse> two = Catalogue.twoInStockProducts();
    String id = Carts.withOneProduct(two.get(0), 1);
    carts.addItem(id, two.get(1).id(), 1).then().statusCode(200);
    assertThat(Carts.read(id).cartItems())
        .extracting(CartItemResponse::productId)
        .containsExactlyInAnyOrder(two.get(0).id(), two.get(1).id());
  }

  @Test(
      groups = {"regression", "cart"},
      description = "Quantity can be changed on an existing line")
  public void updatesQuantity() {
    ProductResponse product = Catalogue.anyInStockProduct();
    String id = Carts.withOneProduct(product, 1);
    carts.updateQuantity(id, product.id(), 5).then().statusCode(200);
    assertThat(Carts.read(id).cartItems().get(0).quantity()).isEqualTo(5);
  }

  @Test(
      groups = {"regression", "cart"},
      description = "Removing the only product leaves the cart empty but existing")
  public void removesProduct() {
    ProductResponse product = Catalogue.anyInStockProduct();
    String id = Carts.withOneProduct(product, 1);
    carts.removeItem(id, product.id()).then().statusCode(204);
    assertThat(Carts.read(id).cartItems()).isEmpty();
  }

  @Test(
      groups = {"regression", "cart"},
      description = "Deleting the cart makes it unreachable (404)")
  public void deletesCart() {
    String id = Carts.withAnyProduct();
    carts.delete(id).then().statusCode(204);
    carts.get(id).then().statusCode(404);
  }

  @Test(
      groups = {"regression", "cart"},
      description = "An unknown cart id is 404")
  public void unknownCartIs404() {
    carts
        .get("01ZZZZZZZZZZZZZZZZZZZZZZZZ")
        .then()
        .statusCode(404)
        .body(matchesJsonSchemaInClasspath("schemas/error.json"));
  }

  @Test(
      groups = {"regression", "cart"},
      description = "Adding an unknown product id is rejected with 422 on product_id")
  public void rejectsUnknownProduct() {
    String id = Carts.empty();
    carts
        .addItem(id, "01ZZZZZZZZZZZZZZZZZZZZZZZZ", 1)
        .then()
        .statusCode(422)
        .body("errors.product_id", Matchers.notNullValue());
  }

  @Test(
      groups = {"regression", "cart"},
      description = "Quantity zero or negative is a validation error")
  public void rejectsNonPositiveQuantity() {
    ProductResponse product = Catalogue.anyInStockProduct();
    String id = Carts.empty();
    carts
        .addItem(id, product.id(), 0)
        .then()
        .statusCode(422)
        .body("errors.quantity", Matchers.notNullValue());
    carts.addItem(id, product.id(), -1).then().statusCode(422);
  }

  @Test(
      groups = {"regression", "cart"},
      description = "A body without product_id is a validation error")
  public void rejectsMissingProductId() {
    String id = Carts.empty();
    carts
        .addItem(id, Map.of("quantity", 1))
        .then()
        .statusCode(422)
        .body("errors.product_id", Matchers.notNullValue());
  }
}
