package io.github.manojmadd.api.clients;

import io.github.manojmadd.api.models.BrandRequest;
import io.restassured.response.Response;
import java.util.Map;

public class BrandsClient extends BaseClient {
  public BrandsClient() {
    super();
  }

  public BrandsClient(String token) {
    super(token);
  }

  public Response list() {
    return given().get("/brands");
  }

  public Response search(String query) {
    return given().queryParam("q", query).get("/brands/search");
  }

  public Response get(String brandId) {
    return given().pathParam("id", brandId).get("/brands/{id}");
  }

  public Response create(BrandRequest brand) {
    return given().body(brand).post("/brands");
  }

  public Response update(String brandId, BrandRequest brand) {
    return given().pathParam("id", brandId).body(brand).put("/brands/{id}");
  }

  public Response patch(String brandId, Map<String, Object> fields) {
    return given().pathParam("id", brandId).body(fields).patch("/brands/{id}");
  }

  public Response delete(String brandId) {
    return given().pathParam("id", brandId).delete("/brands/{id}");
  }
}
