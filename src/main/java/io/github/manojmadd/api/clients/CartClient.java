package io.github.manojmadd.api.clients;

import io.github.manojmadd.api.models.CartItemRequest;
import io.restassured.response.Response;
import java.util.Map;

/** Anonymous shopping cart under /carts; the cart id is the only handle. */
public class CartClient extends BaseClient {
  public Response create() {
    return given().post("/carts");
  }

  public Response addItem(String cartId, String productId, int quantity) {
    return given()
        .pathParam("id", cartId)
        .body(new CartItemRequest(productId, quantity))
        .post("/carts/{id}");
  }

  /** Raw add for malformed-body tests. */
  public Response addItem(String cartId, Map<String, Object> body) {
    return given().pathParam("id", cartId).body(body).post("/carts/{id}");
  }

  public Response get(String cartId) {
    return given().pathParam("id", cartId).get("/carts/{id}");
  }

  public Response updateQuantity(String cartId, String productId, int quantity) {
    return given()
        .pathParam("id", cartId)
        .body(new CartItemRequest(productId, quantity))
        .put("/carts/{id}/product/quantity");
  }

  public Response removeItem(String cartId, String productId) {
    return given()
        .pathParam("id", cartId)
        .pathParam("pid", productId)
        .delete("/carts/{id}/product/{pid}");
  }

  public Response delete(String cartId) {
    return given().pathParam("id", cartId).delete("/carts/{id}");
  }
}
