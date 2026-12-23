package io.github.manojmadd.api.data;

import io.github.manojmadd.api.models.Address;
import io.github.manojmadd.api.models.GuestInvoiceRequest;
import io.github.manojmadd.api.models.InvoiceRequest;
import io.github.manojmadd.api.models.PaymentMethod;
import java.util.Map;

/** Builds invoice payloads from a resolved address, a payment method and a cart id. */
public final class InvoiceBuilder {
  private Address address = AddressResolver.resolve(KnownAddress.INDIA);
  private PaymentMethod method = PaymentMethod.CASH_ON_DELIVERY;
  private Map<String, Object> details = PaymentDetails.valid(PaymentMethod.CASH_ON_DELIVERY);
  private String cartId;

  public static InvoiceBuilder anInvoice() {
    return new InvoiceBuilder();
  }

  public InvoiceBuilder at(KnownAddress known) {
    this.address = AddressResolver.resolve(known);
    return this;
  }

  public InvoiceBuilder address(Address v) {
    this.address = v;
    return this;
  }

  public InvoiceBuilder payingWith(PaymentMethod v) {
    this.method = v;
    this.details = PaymentDetails.valid(v);
    return this;
  }

  public InvoiceBuilder payingWith(PaymentMethod v, Map<String, Object> customDetails) {
    this.method = v;
    this.details = customDetails;
    return this;
  }

  public InvoiceBuilder cart(String v) {
    this.cartId = v;
    return this;
  }

  public InvoiceRequest build() {
    return new InvoiceRequest(
        address.street() + " " + address.houseNumber(),
        address.city(),
        address.state(),
        address.country(),
        address.postalCode(),
        method,
        details,
        cartId);
  }

  public GuestInvoiceRequest buildGuest(String email, String firstName, String lastName) {
    InvoiceRequest i = build();
    return new GuestInvoiceRequest(
        i.billingStreet(),
        i.billingCity(),
        i.billingState(),
        i.billingCountry(),
        i.billingPostalCode(),
        i.paymentMethod(),
        i.paymentDetails(),
        i.cartId(),
        email,
        firstName,
        lastName);
  }
}
