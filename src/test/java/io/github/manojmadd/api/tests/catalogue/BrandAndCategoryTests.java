package io.github.manojmadd.api.tests.catalogue;

import static io.restassured.module.jsv.JsonSchemaValidator.matchesJsonSchemaInClasspath;
import static org.assertj.core.api.Assertions.assertThat;

import io.github.manojmadd.api.clients.BrandsClient;
import io.github.manojmadd.api.clients.CategoriesClient;
import io.github.manojmadd.api.models.BrandResponse;
import io.github.manojmadd.api.models.CategoryResponse;
import io.github.manojmadd.api.specs.SpecFactory;
import io.github.manojmadd.api.support.BaseApiTest;
import java.util.List;
import org.testng.annotations.Test;

/** Brands and categories: the reference data the catalogue filters hang off. */
public class BrandAndCategoryTests extends BaseApiTest {
  private final BrandsClient brands = new BrandsClient();
  private final CategoriesClient categories = new CategoriesClient();

  @Test(
      groups = {"regression", "catalogue"},
      description = "Brands list matches its schema and has unique slugs")
  public void listsBrands() {
    List<BrandResponse> all =
        brands
            .list()
            .then()
            .spec(SpecFactory.okWithinReadSla())
            .body(matchesJsonSchemaInClasspath("schemas/brands.json"))
            .extract()
            .jsonPath()
            .getList("", BrandResponse.class);
    assertThat(all).extracting(BrandResponse::slug).doesNotHaveDuplicates();
  }

  @Test(
      groups = {"regression", "catalogue"},
      description = "A brand by id equals its list entry; an unknown id is 404")
  public void getsBrandByIdAnd404() {
    BrandResponse first =
        brands
            .list()
            .then()
            .statusCode(200)
            .extract()
            .jsonPath()
            .getObject("[0]", BrandResponse.class);
    BrandResponse byId =
        brands.get(first.id()).then().statusCode(200).extract().as(BrandResponse.class);
    assertThat(byId).isEqualTo(first);
    brands.get("01ZZZZZZZZZZZZZZZZZZZZZZZZ").then().statusCode(404);
  }

  @Test(
      groups = {"regression", "catalogue"},
      description = "Brand search matches on name, case-insensitively")
  public void searchesBrands() {
    BrandResponse first =
        brands
            .list()
            .then()
            .statusCode(200)
            .extract()
            .jsonPath()
            .getObject("[0]", BrandResponse.class);
    List<BrandResponse> found =
        brands
            .search(first.name().toLowerCase())
            .then()
            .statusCode(200)
            .extract()
            .jsonPath()
            .getList("", BrandResponse.class);
    assertThat(found).extracting(BrandResponse::id).contains(first.id());
  }

  @Test(
      groups = {"smoke", "regression", "catalogue"},
      description = "The category tree nests sub-categories under their parent")
  public void categoryTreeIsNested() {
    List<CategoryResponse> tree =
        categories
            .tree()
            .then()
            .spec(SpecFactory.okWithinReadSla())
            .body(matchesJsonSchemaInClasspath("schemas/category-tree.json"))
            .extract()
            .jsonPath()
            .getList("", CategoryResponse.class);
    assertThat(tree).allSatisfy(root -> assertThat(root.parentId()).isNull());
    assertThat(tree)
        .anySatisfy(root -> {
          assertThat(root.subCategories()).isNotEmpty();
          assertThat(root.subCategories())
              .allSatisfy(child -> assertThat(child.parentId()).isEqualTo(root.id()));
        });
  }

  @Test(
      groups = {"regression", "catalogue"},
      description = "Flat category list and tree agree on the root categories")
  public void flatListContainsTreeRoots() {
    List<CategoryResponse> flat =
        categories
            .list()
            .then()
            .statusCode(200)
            .extract()
            .jsonPath()
            .getList("", CategoryResponse.class);
    List<CategoryResponse> tree =
        categories
            .tree()
            .then()
            .statusCode(200)
            .extract()
            .jsonPath()
            .getList("", CategoryResponse.class);
    List<String> flatIds = flat.stream().map(CategoryResponse::id).toList();
    assertThat(tree).extracting(CategoryResponse::id).isSubsetOf(flatIds);
  }

  @Test(
      groups = {"regression", "catalogue"},
      description = "Category search finds a known root category")
  public void searchesCategories() {
    CategoryResponse root =
        categories
            .tree()
            .then()
            .statusCode(200)
            .extract()
            .jsonPath()
            .getObject("[0]", CategoryResponse.class);
    List<CategoryResponse> found =
        categories
            .search(root.name())
            .then()
            .statusCode(200)
            .extract()
            .jsonPath()
            .getList("", CategoryResponse.class);
    assertThat(found).extracting(CategoryResponse::id).contains(root.id());
  }

  @Test(
      groups = {"regression", "catalogue"},
      description = "Deleting a brand or category needs admin; anonymous gets 401")
  public void anonymousCannotDeleteReferenceData() {
    BrandResponse first =
        brands
            .list()
            .then()
            .statusCode(200)
            .extract()
            .jsonPath()
            .getObject("[0]", BrandResponse.class);
    brands.delete(first.id()).then().statusCode(401);
    CategoryResponse root =
        categories
            .tree()
            .then()
            .statusCode(200)
            .extract()
            .jsonPath()
            .getObject("[0]", CategoryResponse.class);
    categories.delete(root.id()).then().statusCode(401);
  }
}
