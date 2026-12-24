Feature: Catalogue (Karate)
  A few Karate scenarios beside the REST Assured layer: same API, Karate's schema-by-example style.

  Background:
    * url baseUrl

  Scenario: Status endpoint is up
    Given path 'status'
    When method get
    Then status 200
    And match response == { version: '#string', environment: '#string', app_name: 'Toolshop' }

  Scenario: Products page matches the expected shape
    Given path 'products'
    When method get
    Then status 200
    And match response contains { current_page: 1, per_page: '#number', total: '#number', data: '#[_ > 0]' }
    And match each response.data == { id: '#string', name: '#string', price: '#number', in_stock: '#boolean', brand: '#object', category: '#object', product_image: '#object', description: '#string', is_location_offer: '#boolean', is_rental: '#boolean', co2_rating: '##string', is_eco_friendly: '##boolean' }

  Scenario: Search finds a product by its own name
    Given path 'products'
    When method get
    Then status 200
    * def first = response.data[0]
    Given path 'products', 'search'
    And param q = first.name.split(' ')[0]
    When method get
    Then status 200
    And match response.data[*].id contains first.id

  Scenario: Unknown product is a JSON 404
    Given path 'products', '01ZZZZZZZZZZZZZZZZZZZZZZZZ'
    When method get
    Then status 404
    And match response == { message: '#string' }
