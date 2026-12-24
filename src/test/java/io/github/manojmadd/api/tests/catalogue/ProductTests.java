package io.github.manojmadd.api.tests.catalogue;

import static io.restassured.module.jsv.JsonSchemaValidator.matchesJsonSchemaInClasspath;
import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.core.type.TypeReference;
import io.github.manojmadd.api.clients.ProductsClient;
import io.github.manojmadd.api.models.Page;
import io.github.manojmadd.api.models.ProductResponse;
import io.github.manojmadd.api.specs.SpecFactory;
import io.github.manojmadd.api.support.BaseApiTest;
import io.github.manojmadd.api.support.Catalogue;
import io.github.manojmadd.api.support.Schemas;
import io.restassured.response.Response;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import org.testng.annotations.Test;

/**
 * GET /products: the catalogue a patient browses (medicines and equipment in the mapped domain).
 */
public class ProductTests extends BaseApiTest {
  private static final TypeReference<Page<ProductResponse>> PAGE = new TypeReference<>() {};
  private final ProductsClient products = new ProductsClient();

  @Test(
      groups = {"smoke", "regression", "catalogue"},
      description = "The first page lists products in the paginated envelope within the read SLA")
  public void listsFirstPage() {
    Response response = products.list();
    response
        .then()
        .spec(SpecFactory.okWithinReadSla())
        .body(matchesJsonSchemaInClasspath("schemas/page.json"));
    Schemas.assertNodeMatches(response, "/data/0", "schemas/product.json");
    Page<ProductResponse> page = response.as(PAGE.getType());
    assertThat(page.currentPage()).isEqualTo(1);
    assertThat(page.data()).isNotEmpty().hasSize(page.perPage());
    assertThat(page.total()).isGreaterThan(page.perPage());
  }

  @Test(
      groups = {"regression", "catalogue"},
      description = "Page 2 holds different products than page 1 and reports current_page=2")
  public void paginates() {
    Page<ProductResponse> first = Catalogue.page(1);
    Page<ProductResponse> second = Catalogue.page(2);
    assertThat(second.currentPage()).isEqualTo(2);
    List<String> firstIds = first.data().stream().map(ProductResponse::id).toList();
    assertThat(second.data()).extracting(ProductResponse::id).doesNotContainAnyElementsOf(firstIds);
  }

  @Test(
      groups = {"regression", "catalogue"},
      description = "A page beyond the last one is empty but still a 200 envelope")
  public void pageBeyondLastIsEmpty() {
    Page<ProductResponse> last = Catalogue.page(1);
    Page<ProductResponse> beyond = Catalogue.page(last.lastPage() + 5);
    assertThat(beyond.data()).isEmpty();
    assertThat(beyond.total()).isEqualTo(last.total());
  }

  @Test(
      groups = {"regression", "catalogue"},
      description = "Filtering by brand returns only that brand")
  public void filtersByBrand() {
    ProductResponse any = Catalogue.anyInStockProduct();
    Page<ProductResponse> page =
        products
            .list(Map.of("by_brand", any.brand().id()))
            .then()
            .statusCode(200)
            .extract()
            .as(PAGE.getType());
    assertThat(page.data())
        .isNotEmpty()
        .allSatisfy(p -> assertThat(p.brand().id()).isEqualTo(any.brand().id()));
  }

  @Test(
      groups = {"regression", "catalogue"},
      description = "Filtering by category returns only that category")
  public void filtersByCategory() {
    ProductResponse any = Catalogue.anyInStockProduct();
    Page<ProductResponse> page =
        products
            .list(Map.of("by_category", any.category().id()))
            .then()
            .statusCode(200)
            .extract()
            .as(PAGE.getType());
    assertThat(page.data())
        .isNotEmpty()
        .allSatisfy(p -> assertThat(p.category().id()).isEqualTo(any.category().id()));
  }

  @Test(
      groups = {"regression", "catalogue"},
      description = "A price range keeps every product inside the range")
  public void filtersByPriceRange() {
    Page<ProductResponse> page =
        products
            .list(Map.of("between", "price,10,30"))
            .then()
            .statusCode(200)
            .extract()
            .as(PAGE.getType());
    assertThat(page.data())
        .isNotEmpty()
        .allSatisfy(p -> assertThat(p.price()).isBetween(10.0, 30.0));
  }

  @Test(
      groups = {"regression", "catalogue"},
      description = "sort=price,desc orders the page from most to least expensive")
  public void sortsByPriceDescending() {
    Page<ProductResponse> page =
        products
            .list(Map.of("sort", "price,desc"))
            .then()
            .statusCode(200)
            .extract()
            .as(PAGE.getType());
    List<Double> prices = page.data().stream().map(ProductResponse::price).toList();
    assertThat(prices).isSortedAccordingTo(Comparator.reverseOrder());
  }

  @Test(
      groups = {"regression", "catalogue"},
      description = "sort=name,asc orders the page alphabetically")
  public void sortsByNameAscending() {
    Page<ProductResponse> page =
        products
            .list(Map.of("sort", "name,asc"))
            .then()
            .statusCode(200)
            .extract()
            .as(PAGE.getType());
    List<String> names = page.data().stream().map(p -> p.name().toLowerCase()).toList();
    assertThat(names).isSortedAccordingTo(Comparator.naturalOrder());
  }

  @Test(
      groups = {"smoke", "regression", "catalogue"},
      description = "Search finds products whose name contains the phrase")
  public void searchesByName() {
    ProductResponse any = Catalogue.anyInStockProduct();
    String word = any.name().split(" ")[0];
    Page<ProductResponse> page =
        products.search(word).then().statusCode(200).extract().as(PAGE.getType());
    assertThat(page.data()).isNotEmpty().anySatisfy(p -> assertThat(p.id()).isEqualTo(any.id()));
  }

  @Test(
      groups = {"regression", "catalogue"},
      description = "Search for a nonsense phrase returns an empty page, not an error")
  public void searchWithoutMatchesIsEmpty() {
    Page<ProductResponse> page =
        products
            .search("zzqx-no-such-product-91")
            .then()
            .statusCode(200)
            .extract()
            .as(PAGE.getType());
    assertThat(page.data()).isEmpty();
    assertThat(page.total()).isZero();
  }

  @Test(
      groups = {"smoke", "regression", "catalogue"},
      description = "A product by id matches the product schema and the list entry")
  public void getsProductById() {
    ProductResponse listed = Catalogue.anyInStockProduct();
    ProductResponse detail =
        products
            .get(listed.id())
            .then()
            .spec(SpecFactory.okWithinReadSla())
            .body(matchesJsonSchemaInClasspath("schemas/product.json"))
            .extract()
            .as(ProductResponse.class);
    assertThat(detail.name()).isEqualTo(listed.name());
    assertThat(detail.price()).isEqualTo(listed.price());
  }

  @Test(
      groups = {"regression", "catalogue"},
      description = "An unknown product id is 404 with an error envelope")
  public void unknownProductIs404() {
    products
        .get("01ZZZZZZZZZZZZZZZZZZZZZZZZ")
        .then()
        .statusCode(404)
        .body(matchesJsonSchemaInClasspath("schemas/error.json"));
  }

  @Test(
      groups = {"regression", "catalogue"},
      description = "Related products share the category and exclude the product itself")
  public void relatedProductsShareCategory() {
    ProductResponse any = Catalogue.anyInStockProduct();
    List<ProductResponse> related =
        products
            .related(any.id())
            .then()
            .statusCode(200)
            .extract()
            .jsonPath()
            .getList("", ProductResponse.class);
    assertThat(related)
        .isNotEmpty()
        .allSatisfy(p -> assertThat(p.category().id()).isEqualTo(any.category().id()))
        .noneSatisfy(p -> assertThat(p.id()).isEqualTo(any.id()));
  }

  @Test(
      groups = {"known-gap", "catalogue", "security"},
      description =
          "KNOWN GAP: anonymous POST /products creates a product (expected 401, API answers 201)")
  public void anonymousCannotCreateProduct() {
    ProductResponse any = Catalogue.anyInStockProduct();
    products
        .create(
            new io.github.manojmadd.api.models.ProductRequest(
                "Unauthorised",
                "x",
                1.0,
                any.category().id(),
                any.brand().id(),
                any.productImage().id(),
                false,
                false,
                "A"))
        .then()
        .statusCode(401);
  }
}
