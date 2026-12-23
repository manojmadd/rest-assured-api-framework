package io.github.manojmadd.api.clients;

import io.restassured.response.Response;

/** GET /postcode-lookup: the locality the API expects for a country + postcode. */
public class PostcodeClient extends BaseClient {
  public Response lookup(String country, String postcode, String houseNumber) {
    return given()
        .queryParam("country", country)
        .queryParam("postcode", postcode)
        .queryParam("house_number", houseNumber)
        .get("/postcode-lookup");
  }
}
