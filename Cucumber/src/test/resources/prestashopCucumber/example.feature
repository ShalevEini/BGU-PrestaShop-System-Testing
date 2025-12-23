Feature: Checkout pricing in PrestaShop

  Background:
    Given the store is open

  Scenario: Guest checkout - France - My carrier - Bank wire - total is correct
    Given I continue as a guest
    When I add product "Today is a good day Framed poster" to the cart
    And I proceed to checkout
    And I fill guest personal information:
      | socialTitle | Mr.             |
      | firstName   | Guest           |
      | lastName    | Guest           |
      | email       | Guest9@gmail.com |
      | password    | 122jdksnfis     |
      | birthdate   | 03/02/2004      |
      | agreeTerms  | true            |
      | newsletter  | true            |
      | privacy     | true            |
    And I fill guest address:
      | address | Paris  |
      | zip     | 55555  |
      | city    | Paris  |
      | country | France |
    And I choose shipping "My carrier"
    And I choose payment "Pay by bank wire"
    Then the final total should be "€36.00"
    And the discount condition "None" should appear in the summary
