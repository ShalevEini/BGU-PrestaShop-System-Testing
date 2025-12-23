package prestashopCucumber;

import io.cucumber.datatable.DataTable;
import io.cucumber.java.After;
import io.cucumber.java.Before;
import io.cucumber.java.en.*;

import org.junit.jupiter.api.Assertions;
import org.openqa.selenium.*;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.support.ui.*;

import java.time.Duration;
import java.util.Map;

public class StepDefinitions {

    private static final String BASE_URL = System.getProperty("sut.baseUrl", "http://localhost:8080");

    private WebDriver driver;
    private WebDriverWait wait;

    @Before
    public void setUp() {
        driver = new ChromeDriver();
        driver.manage().window().maximize();
        wait = new WebDriverWait(driver, Duration.ofSeconds(12));
    }

    @After
    public void tearDown() {
        if (driver != null) driver.quit();
    }

    // ---------- Given ----------
    @Given("the store is open")
    public void theStoreIsOpen() {
        driver.get(BASE_URL);
        wait.until(ExpectedConditions.presenceOfElementLocated(By.cssSelector("body")));
    }

    @Given("I continue as a guest")
    public void iContinueAsAGuest() {
        // אין פעולה כאן. אנחנו פשוט נשארים לא מחוברים וממשיכים למסך ה-checkout בתור Guest.
    }

    // ---------- When ----------
    @When("I add product {string} to the cart")
    public void iAddProductToTheCart(String productName) {
        driver.get(BASE_URL);

        By searchInput = By.cssSelector("#search_widget input[name='s'], input[name='s']");
        WebElement input = wait.until(ExpectedConditions.presenceOfElementLocated(searchInput));
        input.clear();
        input.sendKeys(productName);
        input.sendKeys(Keys.ENTER);

        // כניסה לעמוד מוצר (תוצאה ראשונה)
        By firstResult = By.cssSelector(".product-title a, .product-description a");
        click(firstResult);

        // Add to cart
        click(By.cssSelector("button.add-to-cart"));

        // מודאל של “added to cart”
        wait.until(ExpectedConditions.presenceOfElementLocated(By.cssSelector(".modal-dialog, #blockcart-modal")));
    }

    @When("I proceed to checkout")
    public void iProceedToCheckout() {

        // Always go to cart first (guarantees cart exists in session)
        driver.get(BASE_URL + "/cart?action=show");
        wait.until(ExpectedConditions.presenceOfElementLocated(
                By.cssSelector("body#cart, body.page-cart, #cart")
        ));

        // Then go directly to checkout (avoid fragile cart button selectors)
        driver.get(BASE_URL + "/order");

        // Wait for checkout page / personal info step
        wait.until(ExpectedConditions.presenceOfElementLocated(
                By.cssSelector("#checkout-personal-information-step, form#customer-form, body#checkout, body.page-order")
        ));
    }



    /** Returns true if clicked, false otherwise */
    private boolean clickIfExists(By locator) {
        if (!exists(locator)) return false;
        wait.until(ExpectedConditions.elementToBeClickable(locator)).click();
        return true;
    }


    @When("I fill guest personal information:")
    public void iFillGuestPersonalInformation(DataTable dataTable) {
        Map<String, String> m = dataTable.asMap(String.class, String.class);

        // Social title
        String socialTitle = m.get("socialTitle"); // "Mr." / "Mrs."
        if ("Mr.".equalsIgnoreCase(socialTitle) || "Mr".equalsIgnoreCase(socialTitle)) {
            click(By.cssSelector("#field-id_gender-1"));
        } else if ("Mrs.".equalsIgnoreCase(socialTitle) || "Mrs".equalsIgnoreCase(socialTitle)) {
            click(By.cssSelector("#field-id_gender-2"));
        } else {
            throw new IllegalArgumentException("Unsupported socialTitle: " + socialTitle);
        }

        // Fields
        type(By.cssSelector("#field-firstname"), must(m, "firstName"));
        type(By.cssSelector("#field-lastname"), must(m, "lastName"));
        type(By.cssSelector("#field-email"), must(m, "email"));
        type(By.cssSelector("#field-password"), must(m, "password"));
        type(By.cssSelector("#field-birthday"), must(m, "birthdate")); // MM/DD/YYYY לפי המסך שלך

        // Checkboxes לפי מה שהבאת:
        setCheckbox(By.cssSelector("input[name='psgdpr']"), bool(m, "agreeTerms")); // terms & privacy policy
        setCheckbox(By.cssSelector("input[name='newsletter']"), bool(m, "newsletter"));
        setCheckbox(By.cssSelector("input[name='customer_privacy']"), bool(m, "privacy"));

        // Continue
        click(By.cssSelector("form#customer-form button.continue.btn.btn-primary"));
        wait.until(ExpectedConditions.presenceOfElementLocated(By.cssSelector("#checkout-addresses-step")));
    }

    @When("I fill guest address:")
    public void iFillGuestAddress(DataTable dataTable) {
        Map<String, String> m = dataTable.asMap(String.class, String.class);

        // כתובת
        type(By.cssSelector("#field-address1"), must(m, "address"));
        type(By.cssSelector("#field-postcode"), must(m, "zip"));
        type(By.cssSelector("#field-city"), must(m, "city"));

        // מדינה
        Select country = new Select(wait.until(ExpectedConditions.presenceOfElementLocated(By.cssSelector("#field-id_country"))));
        country.selectByVisibleText(must(m, "country"));

        // Continue (Addresses step)
        if (exists(By.cssSelector("button[name='confirm-addresses']"))) {
            click(By.cssSelector("button[name='confirm-addresses']"));
        } else {
            // fallback: הכפתור היחיד של Continue במסך כתובות
            click(By.cssSelector("#checkout-addresses-step button.continue.btn.btn-primary"));
        }

        wait.until(ExpectedConditions.presenceOfElementLocated(By.cssSelector("#checkout-delivery-step")));
    }

    @When("I choose shipping {string}")
    public void iChooseShipping(String shipping) {
        // בוחרים “My carrier”
        By shippingLabel = By.xpath(
                "//*[contains(@id,'checkout-delivery-step')]//*[contains(@class,'delivery-option') or contains(@class,'delivery-options')]"
                        + "//*[self::label or self::div or self::span][contains(normalize-space(.),'" + shipping + "')]"
        );
        click(shippingLabel);

        // Continue (Shipping method)
        if (exists(By.cssSelector("button[name='confirmDeliveryOption']"))) {
            click(By.cssSelector("button[name='confirmDeliveryOption']"));
        } else {
            click(By.cssSelector("#checkout-delivery-step button.continue.btn.btn-primary"));
        }

        wait.until(ExpectedConditions.presenceOfElementLocated(By.cssSelector("#checkout-payment-step")));
    }

    @When("I choose payment {string}")
    public void iChoosePayment(String payment) {
        // בוחרים “Pay by bank wire”
        By paymentLabel = By.xpath("//*[contains(@id,'checkout-payment-step')]//label[contains(normalize-space(.),'" + payment + "')]");
        click(paymentLabel);

        // מסמנים תנאים (כדי שהטופס יהיה תקין)
        By terms = By.cssSelector("input[name*='conditions_to_approve'], input[id*='conditions_to_approve']");
        setCheckbox(terms, true);

        // לא לוחצים Place order — לא ביקשת בתרחיש, והטוטאל כבר מוצג בצד.
    }

    // ---------- Then ----------
    @Then("the final total should be {string}")
    public void theFinalTotalShouldBe(String expectedTotal) {
        double expected = parsePrice(expectedTotal);

        // ה-total בצד ימין
        By total = By.cssSelector(".cart-summary-line.cart-total .value, #js-checkout-summary .cart-total .value");
        String totalText = wait.until(ExpectedConditions.presenceOfElementLocated(total)).getText();
        double actual = parsePrice(totalText);

        Assertions.assertEquals(expected, actual, 0.01, "Final total price mismatch. UI=" + totalText);
    }

    @Then("the discount condition {string} should appear in the summary")
    public void theDiscountConditionShouldAppearInTheSummary(String discountCondition) {
        if ("None".equalsIgnoreCase(discountCondition)) {
            // ב-Prestashop אם אין הנחה — לרוב אין שורה של Discount(s)
            boolean hasDiscountLine = exists(By.cssSelector("#cart-subtotal-discount")) ||
                    driver.getPageSource().toLowerCase().contains("discount(s)");
            Assertions.assertFalse(hasDiscountLine, "Expected NO discount line, but discount seems to exist.");
            return;
        }

        // אם בעתיד תרצה Coupon/VIP נדייק לפי הטקסט האמיתי שיופיע אצלך.
        Assertions.fail("Unsupported discountCondition in this scenario: " + discountCondition);
    }

    // ---------- Helpers ----------
    private void click(By locator) {
        wait.until(ExpectedConditions.elementToBeClickable(locator)).click();
    }

    private void type(By locator, String text) {
        WebElement el = wait.until(ExpectedConditions.presenceOfElementLocated(locator));
        el.clear();
        el.sendKeys(text);
    }

    private boolean exists(By locator) {
        try {
            driver.manage().timeouts().implicitlyWait(Duration.ofMillis(0));
            return !driver.findElements(locator).isEmpty();
        } finally {
            driver.manage().timeouts().implicitlyWait(Duration.ofSeconds(0));
        }
    }

    private void setCheckbox(By locator, boolean shouldBeChecked) {
        WebElement cb = wait.until(ExpectedConditions.presenceOfElementLocated(locator));
        if (cb.isSelected() != shouldBeChecked) {
            cb.click();
        }
    }

    private String must(Map<String, String> m, String key) {
        String v = m.get(key);
        if (v == null || v.isBlank()) {
            throw new IllegalArgumentException("Missing required field in DataTable: " + key);
        }
        return v;
    }

    private boolean bool(Map<String, String> m, String key) {
        return Boolean.parseBoolean(must(m, key));
    }

    private double parsePrice(String text) {
        if (text == null) return 0.0;
        String cleaned = text.replaceAll("[^0-9,\\.]", "");
        if (cleaned.contains(",") && !cleaned.contains(".")) cleaned = cleaned.replace(",", ".");
        else if (cleaned.contains(",") && cleaned.contains(".")) cleaned = cleaned.replace(",", "");
        if (cleaned.isBlank()) return 0.0;
        return Double.parseDouble(cleaned);
    }
}
