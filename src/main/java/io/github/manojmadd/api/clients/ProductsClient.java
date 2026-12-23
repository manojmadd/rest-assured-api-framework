package io.github.manojmadd.api.clients;

import io.github.manojmadd.api.models.ProductRequest;
import io.restassured.response.Response;
import java.util.Map;

/** Catalogue endpoints under /products. */
public class ProductsClient extends BaseClient {
  public ProductsClient() {
    super();
  }

  public ProductsClient(String token) {
    super(token);
  }

  public Response list() {
    return given().get("/products");
  }

  /** Query parameters exactly as the API names them: by_brand, by_category, between, sort, page. */
  public Response list(Map<String, ?> query) {
    return given().queryParams(query).get("/products");
  }

  public Response search(String query) {
    return given().queryParam("q", query).get("/products/search");
  }

  public Response get(String productId) {
    return given().pathParam("id", productId).get("/products/{id}");
  }

  public Response related(String productId) {
    return given().pathParam("id", productId).get("/products/{id}/related");
  }

  public Response create(ProductRequest product) {
    return given().body(product).post("/products");
  }

  public Response update(String productId, ProductRequest product) {
    return given().pathParam("id", productId).body(product).put("/products/{id}");
  }

  public Response patch(String productId, Map<String, Object> fields) {
    return given().pathParam("id", productId).body(fields).patch("/products/{id}");
  }

  public Response delete(String productId) {
    return given().pathParam("id", productId).delete("/products/{id}");
  }

  public Response specs(String productId) {
    return given().pathParam("id", productId).get("/products/{id}/specs");
  }

  public Response specNames() {
    return given().get("/product-specs/names");
  }
}
