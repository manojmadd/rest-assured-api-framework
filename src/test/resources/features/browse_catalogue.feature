@catalogue @regression
Feature: Browse the catalogue
  As a patient I can find medicines and equipment by category, price and name
  so that I order the right item.

  Scenario: The catalogue lists products in pages
    When I request the first page of products
    Then the response status is 200
    And the page holds products with a name and a price
    And the page reports more than one page in total

  Scenario: Filter products by price range
    When I request products priced between 10 and 30
    Then the response status is 200
    And every product on the page costs between 10 and 30

  Scenario: Search for a product by name
    Given I pick an in-stock product from the catalogue
    When I search the catalogue for the first word of its name
    Then the response status is 200
    And the search results include that product

  Scenario: An unknown product id is reported as not found
    When I request the product with id "01ZZZZZZZZZZZZZZZZZZZZZZZZ"
    Then the response status is 404
    And the error message is not empty
