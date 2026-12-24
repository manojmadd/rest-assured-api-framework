package io.github.manojmadd.api.tests.checkout;

import static io.restassured.module.jsv.JsonSchemaValidator.matchesJsonSchemaInClasspath;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import com.fasterxml.jackson.core.type.TypeReference;
import io.github.manojmadd.api.clients.InvoicesClient;
import io.github.manojmadd.api.data.InvoiceBuilder;
import io.github.manojmadd.api.data.KnownAddress;
import io.github.manojmadd.api.data.PaymentDetails;
import io.github.manojmadd.api.data.UserBuilder;
import io.github.manojmadd.api.models.Address;
import io.github.manojmadd.api.models.ApiError;
import io.github.manojmadd.api.models.InvoiceRequest;
import io.github.manojmadd.api.models.InvoiceResponse;
import io.github.manojmadd.api.models.InvoiceStatusRequest;
import io.github.manojmadd.api.models.Page;
import io.github.manojmadd.api.models.PaymentMethod;
import io.github.manojmadd.api.models.ProductResponse;
import io.github.manojmadd.api.support.BaseApiTest;
import io.github.manojmadd.api.support.Carts;
import io.github.manojmadd.api.support.Catalogue;
import io.github.manojmadd.api.support.TestUsers;
import java.util.List;
import org.hamcrest.Matchers;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

/**
 * POST /invoices: turning a cart into an order. The billing address must be the one the API's own
 * postcode lookup returns for country + postcode (rule AddressMatchesCountry), which is why every
 * builder starts from a {@link KnownAddress}. The 201 answer is a slim receipt; status, lines and
 * payment appear on the GET.
 */
public class InvoiceTests extends BaseApiTest {
  private static final TypeReference<Page<InvoiceResponse>> PAGE = new TypeReference<>() {};
  private TestUsers.Registered customer;
  private InvoicesClient invoices;

  @BeforeClass(alwaysRun = true)
  public void registerCustomer() {
    customer = TestUsers.freshCustomer();
    invoices = new InvoicesClient(customer.token());
  }

  @Test(
      groups = {"smoke", "regression", "checkout"},
      description = "Cash-on-delivery checkout creates an invoice whose total equals the cart")
  public void createsInvoiceFromCart() {
    ProductResponse product = Catalogue.anyInStockProduct();
    String cartId = Carts.withOneProduct(product, 2);
    InvoiceRequest request =
        InvoiceBuilder.anInvoice()
            .at(KnownAddress.INDIA)
            .payingWith(PaymentMethod.CASH_ON_DELIVERY)
            .cart(cartId)
            .build();
    InvoiceResponse created =
        invoices
            .create(request)
            .then()
            .statusCode(201)
            .body(matchesJsonSchemaInClasspath("schemas/invoice-created.json"))
            .extract()
            .as(InvoiceResponse.class);
    assertThat(created.subtotal()).isCloseTo(product.price() * 2, within(0.01));
    double discounts = zero(created.additionalDiscountAmount()) + zero(created.ecoDiscountAmount());
    assertThat(created.total()).isCloseTo(created.subtotal() - discounts, within(0.01));
    assertThat(created.billingCity()).isEqualTo(request.billingCity());
    assertThat(created.invoiceNumber()).startsWith("INV-");

    InvoiceResponse stored =
        invoices
            .get(created.id())
            .then()
            .statusCode(200)
            .body(matchesJsonSchemaInClasspath("schemas/invoice.json"))
            .extract()
            .as(InvoiceResponse.class);
    assertThat(stored.status()).isEqualTo("AWAITING_FULFILLMENT");
    assertThat(stored.payment().paymentMethod()).isEqualTo(PaymentMethod.CASH_ON_DELIVERY.wire());
    assertThat(stored.invoicelines()).hasSize(1);
    assertThat(stored.invoicelines().get(0).quantity()).isEqualTo(2);
    assertThat(stored.invoicelines().get(0).productId()).isEqualTo(product.id());
    assertThat(stored.invoicelines().get(0).unitPrice()).isCloseTo(product.price(), within(0.01));
  }

  private static double zero(Double value) {
    return value == null ? 0.0 : value;
  }

  @DataProvider
  public Object[][] methods() {
    return new Object[][] {
      {PaymentMethod.CREDIT_CARD},
      {PaymentMethod.BANK_TRANSFER},
      {PaymentMethod.GIFT_CARD},
      {PaymentMethod.BUY_NOW_PAY_LATER}
    };
  }

  @Test(
      groups = {"regression", "checkout", "payments"},
      dataProvider = "methods",
      description = "Every other payment method also produces an invoice that records the method")
  public void createsInvoiceWithEachMethod(PaymentMethod method) {
    String cartId = Carts.withAnyProduct();
    String id =
        invoices
            .create(InvoiceBuilder.anInvoice().payingWith(method).cart(cartId).build())
            .then()
            .statusCode(201)
            .extract()
            .path("id");
    invoices
        .get(id)
        .then()
        .statusCode(200)
        .body("payment.payment_method", Matchers.equalTo(method.wire()));
  }

  @DataProvider
  public Object[][] addresses() {
    return new Object[][] {{KnownAddress.NETHERLANDS}, {KnownAddress.UNITED_STATES}};
  }

  @Test(
      groups = {"regression", "checkout"},
      dataProvider = "addresses",
      description = "Addresses resolved for other countries are accepted too")
  public void acceptsResolvedAddresses(KnownAddress known) {
    String cartId = Carts.withAnyProduct();
    InvoiceResponse invoice =
        invoices
            .create(InvoiceBuilder.anInvoice().at(known).cart(cartId).build())
            .then()
            .statusCode(201)
            .extract()
            .as(InvoiceResponse.class);
    assertThat(invoice.billingCountry()).isEqualTo(known.country());
  }

  @Test(
      groups = {"regression", "checkout"},
      description = "A city that does not belong to the country is rejected on billing_country")
  public void rejectsCityCountryMismatch() {
    String cartId = Carts.withAnyProduct();
    Address wrong = new Address("1 Test St", "1", "Testville", "TS", "US", "12345");
    ApiError error =
        invoices
            .create(InvoiceBuilder.anInvoice().address(wrong).cart(cartId).build())
            .then()
            .statusCode(422)
            .extract()
            .as(ApiError.class);
    assertThat(error.reasonsFor("billing_country"))
        .anySatisfy(r -> assertThat(r).containsIgnoringCase("does not match"));
  }

  @Test(
      groups = {"known-gap", "checkout"},
      description =
          "KNOWN GAP: POST /invoices accepts card details that /payment/check rejects (expected 422)")
  public void rejectsInvalidCardAtCheckout() {
    String cartId = Carts.withAnyProduct();
    invoices
        .create(
            InvoiceBuilder.anInvoice()
                .payingWith(
                    PaymentMethod.CREDIT_CARD,
                    PaymentDetails.with(PaymentMethod.CREDIT_CARD, "expiration_date", "01/2020"))
                .cart(cartId)
                .build())
        .then()
        .statusCode(422)
        .body("errors.'payment_details.expiration_date'", Matchers.notNullValue());
  }

  @Test(
      groups = {"regression", "checkout"},
      description = "An unknown cart id is rejected")
  public void rejectsUnknownCart() {
    invoices
        .create(InvoiceBuilder.anInvoice().cart("01ZZZZZZZZZZZZZZZZZZZZZZZZ").build())
        .then()
        .statusCode(Matchers.anyOf(Matchers.is(404), Matchers.is(422)));
  }

  @Test(
      groups = {"regression", "checkout"},
      description = "Checkout without a token is 401")
  public void anonymousCannotCheckout() {
    String cartId = Carts.withAnyProduct();
    new InvoicesClient()
        .create(InvoiceBuilder.anInvoice().cart(cartId).build())
        .then()
        .statusCode(401);
  }

  @Test(
      groups = {"regression", "checkout"},
      description = "The customer sees the new invoice in the list and by id, with its lines")
  public void customerSeesOwnInvoice() {
    ProductResponse product = Catalogue.anyInStockProduct();
    String cartId = Carts.withOneProduct(product, 1);
    String id =
        invoices
            .create(InvoiceBuilder.anInvoice().cart(cartId).build())
            .then()
            .statusCode(201)
            .extract()
            .path("id");
    Page<InvoiceResponse> page =
        invoices.list(1).then().statusCode(200).extract().as(PAGE.getType());
    assertThat(page.data()).extracting(InvoiceResponse::id).contains(id);
    InvoiceResponse detail =
        invoices.get(id).then().statusCode(200).extract().as(InvoiceResponse.class);
    assertThat(detail.invoicelines()).hasSize(1);
    assertThat(detail.invoicelines().get(0).productId()).isEqualTo(product.id());
  }

  @Test(
      groups = {"regression", "checkout", "security"},
      description = "A customer cannot read another customer's invoice")
  public void cannotReadOthersInvoice() {
    String id =
        invoices
            .create(InvoiceBuilder.anInvoice().cart(Carts.withAnyProduct()).build())
            .then()
            .statusCode(201)
            .extract()
            .path("id");
    TestUsers.Registered other = TestUsers.freshCustomer();
    new InvoicesClient(other.token())
        .get(id)
        .then()
        .statusCode(Matchers.anyOf(Matchers.is(403), Matchers.is(404)));
    List<InvoiceResponse> theirs =
        new InvoicesClient(other.token())
            .list(1)
            .then()
            .statusCode(200)
            .extract()
            .jsonPath()
            .getList("data", InvoiceResponse.class);
    assertThat(theirs).extracting(InvoiceResponse::id).doesNotContain(id);
  }

  @Test(
      groups = {"regression", "checkout"},
      description = "A guest can check out with name and email instead of a token")
  public void guestCheckout() {
    String cartId = Carts.withAnyProduct();
    new InvoicesClient()
        .createGuest(
            InvoiceBuilder.anInvoice()
                .cart(cartId)
                .buildGuest(UserBuilder.uniqueEmail(), "Guest", "Buyer"))
        .then()
        .statusCode(201)
        .body(matchesJsonSchemaInClasspath("schemas/invoice-created.json"));
  }

  @Test(
      groups = {"known-gap", "checkout"},
      description =
          "KNOWN GAP: a customer can change an invoice status (expected 403, API answers 200)")
  public void customerCannotChangeStatus() {
    String id =
        invoices
            .create(InvoiceBuilder.anInvoice().cart(Carts.withAnyProduct()).build())
            .then()
            .statusCode(201)
            .extract()
            .path("id");
    invoices.updateStatus(id, new InvoiceStatusRequest("SHIPPED", null)).then().statusCode(403);
  }
}
