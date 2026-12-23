package io.github.manojmadd.api.clients;

import io.github.manojmadd.api.models.FavoriteRequest;
import io.restassured.response.Response;

public class FavoritesClient extends BaseClient {
  public FavoritesClient(String token) {
    super(token);
  }

  public Response list() {
    return given().get("/favorites");
  }

  public Response add(String productId) {
    return given().body(new FavoriteRequest(productId)).post("/favorites");
  }

  public Response get(String favoriteId) {
    return given().pathParam("id", favoriteId).get("/favorites/{id}");
  }

  public Response delete(String favoriteId) {
    return given().pathParam("id", favoriteId).delete("/favorites/{id}");
  }
}
