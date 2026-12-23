package io.github.manojmadd.api.tests.contract;

import static io.restassured.module.jsv.JsonSchemaValidator.matchesJsonSchemaInClasspath;

import io.github.manojmadd.api.clients.BrandsClient;
import io.github.manojmadd.api.clients.CategoriesClient;
import io.github.manojmadd.api.clients.ProductsClient;
import io.github.manojmadd.api.clients.StatusClient;
import io.github.manojmadd.api.config.ConfigManager;
import io.github.manojmadd.api.specs.SpecFactory;
import io.github.manojmadd.api.support.BaseApiTest;
import io.github.manojmadd.api.support.Catalogue;
import io.github.manojmadd.api.support.Schemas;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;
import org.hamcrest.Matchers;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

/**
 * Contract checks for the public read endpoints: JSON schema, content type, response-time SLA and
 * the headers every answer must carry. A schema change here is a breaking change for the UI.
 */
public class ContractTests extends BaseApiTest {

  @DataProvider
  public Object[][] readEndpoints() {
    return new Object[][] {
      {
        "GET /status", (Supplier<Response>) () -> new StatusClient().status(), "schemas/status.json"
      },
      {
        "GET /products", (Supplier<Response>) () -> new ProductsClient().list(), "schemas/page.json"
      },
      {"GET /brands", (Supplier<Response>) () -> new BrandsClient().list(), "schemas/brands.json"},
      {
        "GET /categories/tree",
        (Supplier<Response>) () -> new CategoriesClient().tree(),
        "schemas/category-tree.json"
      }
    };
  }

  @Test(
      groups = {"regression", "contract"},
      dataProvider = "readEndpoints",
      description = "Public reads are JSON, match their schema and answer within the read SLA")
  public void publicReadsHonourContract(String name, Supplier<Response> call, String schema) {
    call.get()
        .then()
        .spec(SpecFactory.okWithinReadSla())
        .body(matchesJsonSchemaInClasspath(schema));
  }

  @Test(
      groups = {"regression", "contract"},
      description = "Every product on the first page matches the product schema")
  public void allListedProductsMatchSchema() {
    Schemas.assertEachMatches(new ProductsClient().list(), "/data", "schemas/product.json");
  }

  @Test(
      groups = {"regression", "contract"},
      description = "Error answers are JSON with a message, never an HTML page")
  public void errorsAreJson() {
    new ProductsClient()
        .get("01ZZZZZZZZZZZZZZZZZZZZZZZZ")
        .then()
        .statusCode(404)
        .contentType(ContentType.JSON)
        .body(matchesJsonSchemaInClasspath("schemas/error.json"));
  }

  @Test(
      groups = {"regression", "contract"},
      description = "Unknown query parameters are ignored, not rejected")
  public void unknownQueryParamsAreIgnored() {
    new ProductsClient()
        .list(Map.of("made_up_param", "x"))
        .then()
        .statusCode(200)
        .body("data", Matchers.not(Matchers.empty()));
  }

  @Test(
      groups = {"regression", "contract"},
      description = "A product read stays within the read SLA on five consecutive calls")
  public void productReadIsConsistentlyFast() {
    String id = Catalogue.anyInStockProduct().id();
    for (int i = 0; i < 5; i++) {
      new ProductsClient()
          .get(id)
          .then()
          .statusCode(200)
          .time(Matchers.lessThan(ConfigManager.config().readSlaMs()), TimeUnit.MILLISECONDS);
    }
  }

  @Test(
      groups = {"regression", "contract", "security"},
      description = "The API does not leak its server stack in headers")
  public void noServerStackInHeaders() {
    Response response = new StatusClient().status();
    response.then().statusCode(200).header("X-Powered-By", Matchers.nullValue());
  }
}
