package io.github.manojmadd.api.bdd;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import com.fasterxml.jackson.core.type.TypeReference;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import io.github.manojmadd.api.auth.Credentials;
import io.github.manojmadd.api.clients.AuthClient;
import io.github.manojmadd.api.clients.CartClient;
import io.github.manojmadd.api.clients.InvoicesClient;
import io.github.manojmadd.api.clients.MessagesClient;
import io.github.manojmadd.api.clients.PaymentClient;
import io.github.manojmadd.api.clients.ProductsClient;
import io.github.manojmadd.api.data.InvoiceBuilder;
import io.github.manojmadd.api.data.PaymentDetails;
import io.github.manojmadd.api.data.UserBuilder;
import io.github.manojmadd.api.models.Address;
import io.github.manojmadd.api.models.ApiError;
import io.github.manojmadd.api.models.CartResponse;
import io.github.manojmadd.api.models.ContactRequest;
import io.github.manojmadd.api.models.InvoiceResponse;
import io.github.manojmadd.api.models.Page;
import io.github.manojmadd.api.models.PaymentMethod;
import io.github.manojmadd.api.models.PaymentRequest;
import io.github.manojmadd.api.models.ProductResponse;
import io.github.manojmadd.api.models.UserRequest;
import io.github.manojmadd.api.support.Catalogue;
import io.restassured.response.Response;
import java.util.Map;
import org.hamcrest.Matchers;

/**
 * Step definitions for every feature. Cucumber creates a new instance per scenario, so the fields
 * are the scenario state; the steps call the same clients and builders as the TestNG tests, which
 * is the point of the BDD layer: readable scenarios on top of one implementation.
 */
public class ShopSteps {
  private static final TypeReference<Page<ProductResponse>> PAGE = new TypeReference<>() {};

  private Response response;
  private ProductResponse product;
  private UserRequest registered;
  private String token;
  private String cartId;
  private double cartValue;
  private String invoiceId;

  // ---- catalogue -------------------------------------------------------------------------

  @When("I request the first page of products")
  public void requestFirstPage() {
    response = new ProductsClient().list();
  }

  @When("I request products priced between {int} and {int}")
  public void requestPriceRange(int low, int high) {
    response = new ProductsClient().list(Map.of("between", "price," + low + "," + high));
  }

  @Given("I pick an in-stock product from the catalogue")
  public void pickInStockProduct() {
    product = Catalogue.anyInStockProduct();
  }

  @When("I search the catalogue for the first word of its name")
  public void searchFirstWord() {
    response = new ProductsClient().search(product.name().split(" ")[0]);
  }

  @When("I request the product with id {string}")
  public void requestProductById(String id) {
    response = new ProductsClient().get(id);
  }

  @Then("the page holds products with a name and a price")
  public void pageHoldsProducts() {
    Page<ProductResponse> page = response.as(PAGE.getType());
    assertThat(page.data())
        .isNotEmpty()
        .allSatisfy(p -> {
          assertThat(p.name()).isNotBlank();
          assertThat(p.price()).isPositive();
        });
  }

  @Then("the page reports more than one page in total")
  public void moreThanOnePage() {
    Page<ProductResponse> page = response.as(PAGE.getType());
    assertThat(page.lastPage()).isGreaterThan(1);
  }

  @Then("every product on the page costs between {int} and {int}")
  public void everyProductInRange(int low, int high) {
    Page<ProductResponse> page = response.as(PAGE.getType());
    assertThat(page.data())
        .isNotEmpty()
        .allSatisfy(p -> assertThat(p.price()).isBetween((double) low, (double) high));
  }

  @Then("the search results include that product")
  public void resultsIncludeProduct() {
    Page<ProductResponse> page = response.as(PAGE.getType());
    assertThat(page.data()).extracting(ProductResponse::id).contains(product.id());
  }

  // ---- account ---------------------------------------------------------------------------

  @Given("a new patient registers with valid details")
  public void registerPatient() {
    registered = UserBuilder.aUser().build();
    response = new AuthClient().register(registered);
    response.then().statusCode(201);
  }

  @When("the patient logs in with the same credentials")
  public void loginSameCredentials() {
    response = new AuthClient().login(new Credentials(registered.email(), registered.password()));
    if (response.statusCode() == 200) {
      token = response.path("access_token");
    }
  }

  @When("the patient logs in with a wrong password")
  public void loginWrongPassword() {
    response =
        new AuthClient()
            .login(new Credentials(registered.email(), "Wrong-" + registered.password()));
  }

  @Then("the patient receives a bearer token")
  public void receivesToken() {
    assertThat(token).isNotBlank();
    response.then().body("token_type", Matchers.equalTo("bearer"));
  }

  @Then("the token identifies the patient on \\/users\\/me")
  public void tokenIdentifiesPatient() {
    new AuthClient(token)
        .me()
        .then()
        .statusCode(200)
        .body("email", Matchers.equalTo(registered.email()));
  }

  // ---- checkout --------------------------------------------------------------------------

  @Given("a cart holding {int} unit of an in-stock product")
  public void cartWithProduct(int quantity) {
    product = Catalogue.anyInStockProduct();
    CartClient carts = new CartClient();
    cartId = carts.create().then().statusCode(201).extract().path("id");
    carts.addItem(cartId, product.id(), quantity).then().statusCode(200);
    CartResponse cart = carts.get(cartId).then().statusCode(200).extract().as(CartResponse.class);
    cartValue =
        cart.cartItems().stream().mapToDouble(i -> i.product().price() * i.quantity()).sum();
  }

  @When("the patient checks out the cart paying by {string}")
  public void checkoutPayingBy(String method) {
    response =
        new InvoicesClient(token)
            .create(
                InvoiceBuilder.anInvoice()
                    .payingWith(PaymentMethod.fromWire(method))
                    .cart(cartId)
                    .build());
    if (response.statusCode() == 201) {
      invoiceId = response.path("id");
    }
  }

  @When("the patient checks out with city {string} in country {string}")
  public void checkoutWithCity(String city, String country) {
    Address wrong = new Address("1 Test St", "1", city, "TS", country, "12345");
    response =
        new InvoicesClient(token)
            .create(InvoiceBuilder.anInvoice().address(wrong).cart(cartId).build());
  }

  @When("an anonymous caller checks out the cart")
  public void anonymousCheckout() {
    response = new InvoicesClient().create(InvoiceBuilder.anInvoice().cart(cartId).build());
  }

  @Then("the invoice total equals the cart value")
  public void invoiceTotalEqualsCart() {
    InvoiceResponse invoice = response.as(InvoiceResponse.class);
    assertThat(invoice.subtotal()).isCloseTo(cartValue, within(0.01));
    double discounts = zero(invoice.additionalDiscountAmount()) + zero(invoice.ecoDiscountAmount());
    assertThat(invoice.total()).isCloseTo(cartValue - discounts, within(0.01));
  }

  @Then("the stored invoice records the payment method {string}")
  public void storedInvoiceRecordsMethod(String method) {
    new InvoicesClient(token)
        .get(invoiceId)
        .then()
        .statusCode(200)
        .body("payment.payment_method", Matchers.equalTo(method));
  }

  // ---- payment check ---------------------------------------------------------------------

  @When("a credit card payment is checked with expiry {string}")
  public void checkCreditCard(String expiry) {
    response =
        new PaymentClient()
            .check(
                new PaymentRequest(
                    PaymentMethod.CREDIT_CARD,
                    PaymentDetails.with(PaymentMethod.CREDIT_CARD, "expiration_date", expiry)));
  }

  // ---- contact ---------------------------------------------------------------------------

  @When("a visitor sends the message {string} about {string}")
  public void visitorSendsMessage(String message, String subject) {
    response =
        new MessagesClient()
            .send(new ContactRequest("Pat Visitor", "pat.visitor@example.com", subject, message));
  }

  @Then("the message is stored with status {string}")
  public void messageStoredWithStatus(String status) {
    response
        .then()
        .body("status", Matchers.equalTo(status))
        .body("id", Matchers.not(Matchers.blankString()));
  }

  // ---- shared ----------------------------------------------------------------------------

  @Then("the response status is {int}")
  public void responseStatusIs(int status) {
    response.then().statusCode(status);
  }

  @Then("the error message is not empty")
  public void errorMessageNotEmpty() {
    assertThat(response.as(ApiError.class).message()).isNotBlank();
  }

  @Then("the validation error mentions {string}")
  public void validationErrorMentions(String field) {
    assertThat(response.as(ApiError.class).reasonsFor(field)).isNotEmpty();
  }

  @Then("the message is {string}")
  public void messageIs(String message) {
    response.then().body("message", Matchers.equalTo(message));
  }

  private static double zero(Double value) {
    return value == null ? 0.0 : value;
  }
}
