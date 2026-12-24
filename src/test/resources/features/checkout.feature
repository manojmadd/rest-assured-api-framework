@checkout @payments @regression
Feature: Order and pay
  A patient fills a cart and pays with one of the accepted methods.

  Background:
    Given a new patient registers with valid details
    And the patient logs in with the same credentials

  Scenario Outline: Checkout with each payment method
    Given a cart holding 1 unit of an in-stock product
    When the patient checks out the cart paying by "<method>"
    Then the response status is 201
    And the invoice total equals the cart value
    And the stored invoice records the payment method "<method>"

    Examples:
      | method            |
      | cash-on-delivery  |
      | credit-card       |
      | bank-transfer     |
      | buy-now-pay-later |
      | gift-card         |

  Scenario: A billing city that does not belong to the country is refused
    Given a cart holding 1 unit of an in-stock product
    When the patient checks out with city "Testville" in country "US"
    Then the response status is 422
    And the validation error mentions "billing_country"

  Scenario: Checkout needs a signed-in patient
    Given a cart holding 1 unit of an in-stock product
    When an anonymous caller checks out the cart
    Then the response status is 401
