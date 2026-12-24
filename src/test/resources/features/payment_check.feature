@payments @regression
Feature: Payment details are validated before the order
  The payment check rejects bad card data so a patient is told early.

  Scenario: An expired card is rejected on the expiry field
    When a credit card payment is checked with expiry "01/2020"
    Then the response status is 422
    And the validation error mentions "payment_details.expiration_date"

  Scenario: A valid card passes the check
    When a credit card payment is checked with expiry "12/2030"
    Then the response status is 200
    And the message is "Payment was successful"
