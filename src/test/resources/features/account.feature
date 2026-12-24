@account @regression
Feature: Patient account
  Registration and login protect every order with a personal token.

  Scenario: A new patient registers and logs in
    Given a new patient registers with valid details
    Then the response status is 201
    When the patient logs in with the same credentials
    Then the response status is 200
    And the patient receives a bearer token
    And the token identifies the patient on /users/me

  Scenario: A wrong password is rejected without revealing why
    Given a new patient registers with valid details
    When the patient logs in with a wrong password
    Then the response status is 401
    And the error message is not empty
