package io.github.manojmadd.api.tests.admin;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.manojmadd.api.clients.InvoicesClient;
import io.github.manojmadd.api.clients.ReportsClient;
import io.github.manojmadd.api.clients.UsersClient;
import io.github.manojmadd.api.data.InvoiceBuilder;
import io.github.manojmadd.api.models.InvoiceResponse;
import io.github.manojmadd.api.models.InvoiceStatusRequest;
import io.github.manojmadd.api.models.UserResponse;
import io.github.manojmadd.api.support.BaseApiTest;
import io.github.manojmadd.api.support.Carts;
import io.github.manojmadd.api.support.TestUsers;
import java.util.List;
import org.hamcrest.Matchers;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

/**
 * What the pharmacy back office can do and a customer cannot. The admin account is shared with the
 * whole internet, so these tests only read, and only change invoices this run created.
 */
public class AdminTests extends BaseApiTest {

  @DataProvider
  public Object[][] reports() {
    return new Object[][] {
      {"total-sales-per-country"}, {"top10-purchased-products"}, {"top10-best-selling-categories"},
      {"total-sales-of-years"}, {"average-sales-per-month"}, {"average-sales-per-week"},
      {"customers-by-country"}
    };
  }

  @Test(
      groups = {"regression", "admin"},
      dataProvider = "reports",
      description = "Each report answers 200 with a JSON array for the admin")
  public void adminReadsReports(String report) {
    new ReportsClient(TestUsers.adminToken())
        .get(report)
        .then()
        .statusCode(200)
        .body("$", Matchers.instanceOf(List.class));
  }

  @Test(
      groups = {"regression", "admin", "security"},
      dataProvider = "reports",
      description = "The same report is 403 for a customer and 401 anonymously")
  public void customerCannotReadReports(String report) {
    TestUsers.Registered customer = TestUsers.freshCustomer();
    new ReportsClient(customer.token()).get(report).then().statusCode(403);
    new ReportsClient(null).get(report).then().statusCode(401);
  }

  @Test(
      groups = {"regression", "admin"},
      description = "Admin can find a freshly registered customer by email")
  public void adminSearchesUsers() {
    TestUsers.Registered customer = TestUsers.freshCustomer();
    List<UserResponse> found =
        new UsersClient(TestUsers.adminToken())
            .search(customer.request().email())
            .then()
            .statusCode(200)
            .extract()
            .jsonPath()
            .getList("data", UserResponse.class);
    assertThat(found).extracting(UserResponse::id).contains(customer.id());
  }

  @Test(
      groups = {"regression", "admin"},
      description = "Admin moves an invoice through its status flow")
  public void adminUpdatesInvoiceStatus() {
    TestUsers.Registered customer = TestUsers.freshCustomer();
    String id =
        new InvoicesClient(customer.token())
            .create(InvoiceBuilder.anInvoice().cart(Carts.withAnyProduct()).build())
            .then()
            .statusCode(201)
            .extract()
            .path("id");
    InvoicesClient admin = new InvoicesClient(TestUsers.adminToken());
    admin
        .updateStatus(id, new InvoiceStatusRequest("AWAITING_SHIPMENT", "Packed"))
        .then()
        .statusCode(200)
        .body("success", Matchers.equalTo(true));
    InvoiceResponse after =
        admin.get(id).then().statusCode(200).extract().as(InvoiceResponse.class);
    assertThat(after.status()).isEqualTo("AWAITING_SHIPMENT");
    assertThat(after.statusMessage()).isEqualTo("Packed");
    admin
        .updateStatus(id, new InvoiceStatusRequest("DELIVERED_TO_MARS", null))
        .then()
        .statusCode(422);
  }

  @Test(
      groups = {"regression", "admin"},
      description = "Admin sees every invoice, including a customer's new one")
  public void adminListsAllInvoices() {
    TestUsers.Registered customer = TestUsers.freshCustomer();
    String id =
        new InvoicesClient(customer.token())
            .create(InvoiceBuilder.anInvoice().cart(Carts.withAnyProduct()).build())
            .then()
            .statusCode(201)
            .extract()
            .path("id");
    InvoiceResponse seen =
        new InvoicesClient(TestUsers.adminToken())
            .get(id)
            .then()
            .statusCode(200)
            .extract()
            .as(InvoiceResponse.class);
    assertThat(seen.userId()).isEqualTo(customer.id());
  }
}
