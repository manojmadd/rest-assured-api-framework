@contact @regression
Feature: Contact the pharmacy
  Scenario: A visitor sends a question
    When a visitor sends the message "Is the blood-pressure monitor compatible with large cuffs?" about "website"
    Then the response status is 200
    And the message is stored with status "NEW"
