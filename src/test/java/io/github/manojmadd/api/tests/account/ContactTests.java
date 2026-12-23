package io.github.manojmadd.api.tests.account;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.manojmadd.api.clients.MessagesClient;
import io.github.manojmadd.api.models.ContactRequest;
import io.github.manojmadd.api.models.MessageResponse;
import io.github.manojmadd.api.support.BaseApiTest;
import io.github.manojmadd.api.support.TestUsers;
import org.hamcrest.Matchers;
import org.testng.annotations.Test;

/** /messages: the contact form a patient uses to ask the pharmacy something. */
public class ContactTests extends BaseApiTest {

  @Test(
      groups = {"regression", "contact"},
      description = "An anonymous message with name and email is accepted")
  public void anonymousMessageIsAccepted() {
    new MessagesClient()
        .send(
            new ContactRequest(
                "Pat Visitor",
                "pat.visitor@example.com",
                "website",
                "Is the blood-pressure monitor compatible with large cuffs? Asking before I order."))
        .then()
        .statusCode(200)
        .body("id", Matchers.not(Matchers.blankString()))
        .body("status", Matchers.equalTo("NEW"));
  }

  @Test(
      groups = {"regression", "contact"},
      description = "A logged-in customer's message is stored against the account")
  public void customerMessageIsLinkedToAccount() {
    TestUsers.Registered customer = TestUsers.freshCustomer();
    MessagesClient mine = new MessagesClient(customer.token());
    MessageResponse sent =
        mine.send(
                new ContactRequest(
                    null,
                    null,
                    "return",
                    "I would like to return the unopened thermometer from my last order, please."))
            .then()
            .statusCode(200)
            .extract()
            .as(MessageResponse.class);
    MessageResponse read =
        mine.get(sent.id()).then().statusCode(200).extract().as(MessageResponse.class);
    assertThat(read.subject()).isEqualTo("return");
    assertThat(read.userId()).isEqualTo(customer.id());
  }

  @Test(
      groups = {"regression", "contact"},
      description = "Subject and message are mandatory; message has a minimum length")
  public void validatesMessageFields() {
    new MessagesClient()
        .send(new ContactRequest("Pat", "pat@example.com", "", ""))
        .then()
        .statusCode(422)
        .body("errors.subject", Matchers.notNullValue())
        .body("errors.message", Matchers.notNullValue());
    new MessagesClient()
        .send(new ContactRequest("Pat", "pat@example.com", "website", "short"))
        .then()
        .statusCode(422)
        .body("errors.message", Matchers.notNullValue());
  }

  @Test(
      groups = {"regression", "contact"},
      description = "Listing messages needs a token")
  public void listingNeedsToken() {
    new MessagesClient().list(1).then().statusCode(401);
  }
}
