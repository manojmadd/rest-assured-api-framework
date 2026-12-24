Feature: Cart (Karate)

  Background:
    * url baseUrl

  Scenario: Create a cart, add an in-stock product, read it back
    Given path 'products'
    When method get
    Then status 200
    * def product = karate.filter(response.data, function(p){ return p.in_stock && !p.is_rental })[0]
    Given path 'carts'
    When method post
    Then status 201
    * def cartId = response.id
    Given path 'carts', cartId
    And request { product_id: '#(product.id)', quantity: 2 }
    When method post
    Then status 200
    Given path 'carts', cartId
    When method get
    Then status 200
    And match response.cart_items == '#[1]'
    And match response.cart_items[0] contains { product_id: '#(product.id)', quantity: 2 }
