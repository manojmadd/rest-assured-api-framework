package io.github.manojmadd.api.support;

import io.github.manojmadd.api.clients.CartClient;
import io.github.manojmadd.api.models.CartResponse;
import io.github.manojmadd.api.models.ProductResponse;

/** Builds carts in the state a test needs, so checkout tests do not repeat cart plumbing. */
public final class Carts {
  private Carts() {}

  public static String empty() {
    return new CartClient().create().then().statusCode(201).extract().path("id");
  }

  /** A cart holding one in-stock product in the given quantity; returns the cart id. */
  public static String withOneProduct(ProductResponse product, int quantity) {
    String cartId = empty();
    new CartClient().addItem(cartId, product.id(), quantity).then().statusCode(200);
    return cartId;
  }

  public static String withAnyProduct() {
    return withOneProduct(Catalogue.anyInStockProduct(), 1);
  }

  public static CartResponse read(String cartId) {
    return new CartClient().get(cartId).then().statusCode(200).extract().as(CartResponse.class);
  }
}
