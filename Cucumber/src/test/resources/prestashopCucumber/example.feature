Feature: Checkout Process for Guest Users (Group A)

  Background:
    Given the store is open

  Scenario Outline: VIP User checkout with various locations and discounts
    Given I log in as a VIP user
    When I select the product "Today is a good day Framed poster"
    And I select the dimension "<Dimension>"
    And I set the quantity to "<Quantity>"
    And I proceed to checkout
    And I select the address with alias "<AddressAlias>"
    And I apply the promo code "<PromoCode>" if provided
    And I choose shipping "<ShippingCarrier>"
    And I choose payment "<PaymentMethod>"
    Then the final total should be "<ExpectedPrice>"

    Examples:
      | Test_ID | AddressAlias | ShippingCarrier   | Dimension | Quantity | PaymentMethod    | PromoCode | ExpectedPrice |
      | 3       | FRN          | My carrier        | 80x120cm  | 3        | Pay by bank wire |           | €198.97       |
      | 6       | USA          | Click and collect | 80x120cm  | 1        | Pay by bank wire | 37XHSGU1  | €63.99        |
      | 7       | UK           | My carrier        | 60x90cm   | 3        | Pay by check     |           | €126.07       |
      | 10      | UK           | My carrier        | 60x90cm   | 1        | Pay by bank wire |           | €51.1         |
      | 11      | FRN          | Click and collect | 80x120cm  | 1        | Pay by check     |           | €71.1         |
      | 12      | USA          | Click and collect | 60x90cm   | 3        | Pay by bank wire |           | €119.07       |

  Scenario Outline: Registered User checkout with address selection
    Given I log in as a registered user
    When I select the product "Today is a good day Framed poster"
    And I select the dimension "<Dimension>"
    And I set the quantity to "<Quantity>"
    And I proceed to checkout
    And I select the address with alias "<AddressAlias>"
    And I apply the promo code "<PromoCode>" if provided
    And I choose shipping "<ShippingCarrier>"
    And I choose payment "<PaymentMethod>"
    Then the final total should be "<ExpectedPrice>"

    Examples:
      | Test_ID | AddressAlias | ShippingCarrier   | Dimension | Quantity | PaymentMethod    | PromoCode | ExpectedPrice |
      | 2       | UK           | Click and collect | 80x120cm  | 1        | Pay by bank wire |           | €79.00        |
      | 5       | FRN          | My carrier        | 60x90cm   | 3        | Pay by check     | 37XHSGU1  | €126.07       |
      | 9       | USA          | My carrier        | 60x90cm   | 3        | Pay by bank wire |           | €139.30       |


  Scenario Outline: Guest checkout with various locations and discounts
    Given I continue as a guest
    When I select the product "Today is a good day Framed poster"
    And I select the dimension "<Dimension>"
    And I set the quantity to "<Quantity>"
    And I proceed to checkout
    And I fill guest personal information:
      | socialTitle | Mr.             |
      | firstName   | Guest           |
      | lastName    | User            |
      | email       | AUTO            |
      | password    | 122jdksnfis     |
      | birthdate   | 01/01/1990      |
      | agreeTerms  | true            |
      | newsletter  | false           |
      | privacy     | true            |
    And I fill guest address:
      | address | 123 Test Street |
      | city    | Test City       |
      | zip     | <ZipCode>       |
      | country | <Country>       |
      | state   | <State>         |
    And I apply the promo code "<PromoCode>" if provided
    And I choose shipping "<ShippingCarrier>"
    And I choose payment "<PaymentMethod>"
    Then the final total should be "<ExpectedPrice>"

    Examples:
      | Test_ID | Country        | State      | ZipCode | ShippingCarrier    | Dimension | Quantity | PaymentMethod    | PromoCode | ExpectedPrice |
      | 1       | United States  | California | 90210   | My carrier         | 60x90cm   | 3        | Pay by bank wire |           | €139.30       |
      | 4       | United Kingdom |            | 12345   | Click and collect  | 60x90cm   | 1        | Pay by bank wire | 37XHSGU1  | €44.10        |
      | 8       | France         |            | 75001   | Click and collect  | 80x120cm  | 1        | Pay by bank wire |           | €79.00        |