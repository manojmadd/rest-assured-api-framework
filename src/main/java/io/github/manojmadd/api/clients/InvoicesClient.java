package io.github.manojmadd.api.clients;

import io.github.manojmadd.api.models.GuestInvoiceRequest;
import io.github.manojmadd.api.models.InvoiceRequest;
import io.github.manojmadd.api.models.InvoiceStatusRequest;
import io.restassured.response.Response;
import java.util.Map;

/** Orders under /invoices. Customers see their own, admins everything. */
public class InvoicesClient extends BaseClient {
  public InvoicesClient() {
    super();
  }

  public InvoicesClient(String token) {
    super(token);
  }

  public Response list(int page) {
    return given().queryParam("page", page).get("/invoices");
  }

  public Response create(InvoiceRequest invoice) {
    return given().body(invoice).post("/invoices");
  }

  /** Raw create for malformed-body tests. */
  public Response create(Map<String, Object> body) {
    return given().body(body).post("/invoices");
  }

  public Response createGuest(GuestInvoiceRequest invoice) {
    return given().body(invoice).post("/invoices/guest");
  }

  public Response get(String invoiceId) {
    return given().pathParam("id", invoiceId).get("/invoices/{id}");
  }

  public Response search(String query) {
    return given().queryParam("q", query).get("/invoices/search");
  }

  public Response updateStatus(String invoiceId, InvoiceStatusRequest status) {
    return given().pathParam("id", invoiceId).body(status).put("/invoices/{id}/status");
  }

  public Response pdfStatus(String invoiceNumber) {
    return given().pathParam("n", invoiceNumber).get("/invoices/{n}/download-pdf-status");
  }

  public Response downloadPdf(String invoiceNumber) {
    return given().pathParam("n", invoiceNumber).get("/invoices/{n}/download-pdf");
  }
}
