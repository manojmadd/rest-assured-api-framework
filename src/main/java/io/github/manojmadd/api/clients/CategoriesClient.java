package io.github.manojmadd.api.clients;

import io.github.manojmadd.api.models.CategoryRequest;
import io.restassured.response.Response;

public class CategoriesClient extends BaseClient {
  public CategoriesClient() {
    super();
  }

  public CategoriesClient(String token) {
    super(token);
  }

  public Response list() {
    return given().get("/categories");
  }

  public Response tree() {
    return given().get("/categories/tree");
  }

  public Response tree(String categoryId) {
    return given().pathParam("id", categoryId).get("/categories/tree/{id}");
  }

  public Response search(String query) {
    return given().queryParam("q", query).get("/categories/search");
  }

  public Response create(CategoryRequest category) {
    return given().body(category).post("/categories");
  }

  public Response update(String categoryId, CategoryRequest category) {
    return given().pathParam("id", categoryId).body(category).put("/categories/{id}");
  }

  public Response delete(String categoryId) {
    return given().pathParam("id", categoryId).delete("/categories/{id}");
  }
}
