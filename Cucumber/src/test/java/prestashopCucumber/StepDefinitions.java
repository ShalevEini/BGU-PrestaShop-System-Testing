package prestashopCucumber;

import org.openqa.selenium.chrome.ChromeOptions;
import java.util.HashMap;
import java.util.Map;
import io.cucumber.datatable.DataTable;
import io.cucumber.java.After;
import io.cucumber.java.Before;
import io.cucumber.java.en.*;
import java.util.List;
import org.junit.jupiter.api.Assertions;
import org.openqa.selenium.*;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.support.ui.*;
import java.time.Duration;
import java.util.UUID;

public class StepDefinitions {
    private String runEmail;
    private static final String BASE_URL = System.getProperty("sut.baseUrl", "http://localhost:8080");

    private WebDriver driver;
    private WebDriverWait wait;

    @Before
    public void setUp() {
        ChromeOptions options = new ChromeOptions();

        // Disable Chrome "save address/password" popups that break clicks
        Map<String, Object> prefs = new HashMap<>();
        prefs.put("profile.password_manager_enabled", false);
        prefs.put("credentials_enable_service", false);
        prefs.put("autofill.profile_enabled", false);
        prefs.put("autofill.credit_card_enabled", false);
        prefs.put("profile.password_manager_leak_detection", false);
        options.setExperimentalOption("prefs", prefs);

        options.addArguments("--disable-features=PasswordLeakDetection");
        options.addArguments("--disable-save-password-bubble");

        driver = new ChromeDriver(options);
        driver.manage().window().maximize();

        // We work with explicit waits only (much more stable)
        driver.manage().timeouts().implicitlyWait(Duration.ofSeconds(0));

        wait = new WebDriverWait(driver, Duration.ofSeconds(12));
    }

    @After
    public void tearDown() {
        if (driver != null)
            driver.quit();
    }

    // ---------- Given ----------
    @Given("the store is open")
    public void theStoreIsOpen() {
        driver.get(BASE_URL);
        wait.until(ExpectedConditions.presenceOfElementLocated(By.cssSelector("body")));
    }

    @Given("I continue as a guest")
    public void iContinueAsAGuest() {
        // אין פעולה כאן. אנחנו פשוט נשארים לא מחוברים וממשיכים למסך ה-checkout בתור
        // Guest.
    }

    @Given("I log in as a registered user")
    public void iLogInAsARegisteredUser() {
        driver.get(BASE_URL);

        // Check if already logged in
        if (!driver.findElements(By.cssSelector(".user-info .account")).isEmpty()) {
            return;
        }

        // Click "Sign in"
        By signInLink = By.cssSelector(".user-info a[title='Log in to your customer account'], .user-info a.login");
        clickRobust(signInLink);

        // Fill login form
        type(By.cssSelector("#field-email"), "pub@prestashop.com");
        type(By.cssSelector("#field-password"), "123456789");
        clickRobust(By.cssSelector("#submit-login"));

        // Verify logged in
        wait.until(ExpectedConditions.presenceOfElementLocated(By.cssSelector(".user-info .account")));
    }

    @Given("I log in as a VIP user")
    public void iLogInAsAVIPUser() {
        driver.get(BASE_URL);

        // Check if already logged in
        if (!driver.findElements(By.cssSelector(".user-info .account")).isEmpty()) {
            return;
        }

        // Click "Sign in"
        By signInLink = By.cssSelector(".user-info a[title='Log in to your customer account'], .user-info a.login");
        clickRobust(signInLink);

        // Fill login form
        type(By.cssSelector("#field-email"), "pub1@prestashop.com");
        type(By.cssSelector("#field-password"), "122jdksnfis");
        clickRobust(By.cssSelector("#submit-login"));

        // Verify logged in
        wait.until(ExpectedConditions.presenceOfElementLocated(By.cssSelector(".user-info .account")));
    }

    // ---------- When ----------
    @When("I add product {string} to the cart")
    public void iAddProductToTheCart(String productName) {
        searchAndSelectProduct(productName);

        // Add to cart (use Prestashop's most stable hook)
        By addToCart = By.cssSelector("button[data-button-action='add-to-cart'], button.add-to-cart");
        wait.until(ExpectedConditions.elementToBeClickable(addToCart));
        clickRobust(addToCart);

        // Wait until cart is actually updated (modal OR header cart counter)
        waitUntilCartHasAtLeastOneItem();

        // Final verification in cart page (must show an item row)
        driver.get(BASE_URL + "/cart?action=show");
        wait.until(ExpectedConditions.presenceOfElementLocated(By.cssSelector("body#cart, body.page-cart, #cart")));

        boolean hasItemRow = !driver.findElements(By.cssSelector(".cart-item, .js-cart-line-product")).isEmpty();
        Assertions.assertTrue(hasItemRow,
                "Cart is still empty after clicking Add to cart. The click did not add an item in this Selenium session.");
    }

    @When("I select the product {string}")
    public void iSelectTheProduct(String productName) {
        searchAndSelectProduct(productName);
    }

    @And("I select the dimension {string}")
    public void iSelectTheDimension(String dimension) {
        if (dimension == null || dimension.isEmpty())
            return;

        By selectLocator = By.cssSelector(".product-variants select");
        if (!driver.findElements(selectLocator).isEmpty()) {
            WebElement selectElem = driver.findElement(selectLocator);
            Select select = new Select(selectElem);
            try {
                select.selectByVisibleText(dimension);
            } catch (Exception e) {
                for (WebElement option : select.getOptions()) {
                    if (option.getText().contains(dimension)) {
                        option.click();
                        break;
                    }
                }
            }
        }
        try {
            Thread.sleep(1000);
        } catch (InterruptedException e) {
        }
    }

    @And("I set the quantity to {string}")
    public void iSetTheQuantityTo(String quantity) {
        By qtyInput = By.cssSelector("#quantity_wanted");
        WebElement input = wait.until(ExpectedConditions.elementToBeClickable(qtyInput));
        input.sendKeys(Keys.CONTROL + "a");
        input.sendKeys(Keys.DELETE);
        input.sendKeys(quantity);
        input.sendKeys(Keys.TAB);

        By addToCart = By.cssSelector("button[data-button-action='add-to-cart'], button.add-to-cart");
        wait.until(ExpectedConditions.elementToBeClickable(addToCart));
        clickRobust(addToCart);

        waitUntilCartHasAtLeastOneItem();
    }

    @When("I proceed to checkout")
    public void iProceedToCheckout() {

        // Go to cart page
        driver.get(BASE_URL + "/cart?action=show");

        wait.until(ExpectedConditions.or(
                ExpectedConditions.presenceOfElementLocated(By.cssSelector("body#cart")),
                ExpectedConditions.presenceOfElementLocated(By.cssSelector("body.page-cart")),
                ExpectedConditions.urlContains("/cart")));

        // If cart is empty - fail fast with a clear message
        boolean isEmpty = driver.getPageSource().toLowerCase().contains("there are no more items in your cart");
        if (isEmpty) {
            throw new AssertionError("Cart is empty before checkout. Fix the Add-to-cart step first.");
        }

        // Go directly to checkout (avoid fragile buttons / disabled checkout)
        driver.get(BASE_URL + "/order");

        // Wait for checkout page
        wait.until(ExpectedConditions.or(
                ExpectedConditions.presenceOfElementLocated(By.cssSelector("#checkout-personal-information-step")),
                ExpectedConditions.presenceOfElementLocated(By.cssSelector("form#customer-form")),
                ExpectedConditions.presenceOfElementLocated(By.cssSelector("body#checkout"))));
    }

    @When("I fill guest personal information:")
    public void iFillGuestPersonalInformation(DataTable dataTable) {
        Map<String, String> m = dataTable.asMap(String.class, String.class);

        // Make sure we are on the correct step/form
        wait.until(ExpectedConditions.visibilityOfElementLocated(By.cssSelector("form#customer-form")));

        // --- Social title (Prestashop radios are often clickable via LABEL, not INPUT)
        // ---
        String socialTitle = must(m, "socialTitle"); // "Mr." / "Mrs."
        if (socialTitle.equalsIgnoreCase("Mr.") || socialTitle.equalsIgnoreCase("Mr")) {
            click(By.cssSelector("label[for='field-id_gender-1']"));
        } else if (socialTitle.equalsIgnoreCase("Mrs.") || socialTitle.equalsIgnoreCase("Mrs")) {
            click(By.cssSelector("label[for='field-id_gender-2']"));
        } else {
            throw new IllegalArgumentException("Unsupported socialTitle: " + socialTitle);
        }

        // --- Fields ---
        type(By.cssSelector("#field-firstname"), must(m, "firstName"));
        type(By.cssSelector("#field-lastname"), must(m, "lastName"));
        String email = m.get("email");
        if (email == null || email.isBlank() || email.equalsIgnoreCase("AUTO")) {
            if (runEmail == null) {
                runEmail = "guest_" + System.currentTimeMillis() + "_"
                        + UUID.randomUUID().toString().substring(0, 6)
                        + "@example.com";
            }
            email = runEmail;
        }
        type(By.cssSelector("#field-email"), email);

        type(By.cssSelector("#field-password"), must(m, "password"));
        type(By.cssSelector("#field-birthday"), must(m, "birthdate"));

        // --- Checkboxes ---
        setCheckbox(By.cssSelector("input[name='psgdpr']"), bool(m, "agreeTerms"));
        setCheckbox(By.cssSelector("input[name='newsletter']"), bool(m, "newsletter"));
        setCheckbox(By.cssSelector("input[name='customer_privacy']"), bool(m, "privacy"));

        // --- Continue (personal info step) ---
        click(By.cssSelector("form#customer-form button.continue.btn.btn-primary"));

        // Next step should appear
        wait.until(ExpectedConditions.presenceOfElementLocated(By.cssSelector("#checkout-addresses-step")));
    }

    @When("I fill guest address:")
    public void iFillGuestAddress(DataTable dataTable) {
        Map<String, String> m = dataTable.asMap(String.class, String.class);

        type(By.cssSelector("#field-address1"), must(m, "address"));
        type(By.cssSelector("#field-postcode"), must(m, "zip"));
        type(By.cssSelector("#field-city"), must(m, "city"));

        Select country = new Select(wait.until(
                ExpectedConditions.presenceOfElementLocated(By.cssSelector("#field-id_country"))));
        country.selectByVisibleText(must(m, "country"));

        // Handle State if present (required for US)
        if (m.containsKey("state") && m.get("state") != null && !m.get("state").isEmpty()) {
            By stateLocator = By.cssSelector("#field-id_state");
            // Wait for state dropdown to be interactive (it might reload after country
            // selection)
            wait.until(ExpectedConditions.elementToBeClickable(stateLocator));
            Select state = new Select(driver.findElement(stateLocator));
            state.selectByVisibleText(m.get("state"));
        }

        // Continue (Addresses step)
        if (exists(By.cssSelector("button[name='confirm-addresses']"))) {
            click(By.cssSelector("button[name='confirm-addresses']"));
        } else {
            click(By.cssSelector("#checkout-addresses-step button.continue.btn.btn-primary"));
        }

        wait.until(ExpectedConditions.presenceOfElementLocated(By.cssSelector("#checkout-delivery-step")));
    }

    @When("I select the address with alias {string}")
    public void selectAddressByAlias(String alias) {
        // Ensure we are at the address step
        wait.until(ExpectedConditions.presenceOfElementLocated(By.id("checkout-addresses-step")));

        // Find the 'article' element that contains the alias text (e.g., "USA")
        // The screenshot shows the alias is a header or label inside the box
        String xpath = "//article[contains(., '" + alias + "')]";
        driver.findElement(By.xpath(xpath)).click();

        // Click continue
        By continueBtn = By.cssSelector("#checkout-addresses-step button[name='confirm-addresses']");
        safeClick(wait.until(ExpectedConditions.elementToBeClickable(continueBtn)));

        wait.until(ExpectedConditions.presenceOfElementLocated(By.id("checkout-delivery-step")));
    }

    @When("I choose shipping {string}")
    public void iChooseShipping(String shipping) {

        // Make sure delivery step is reachable/open
        wait.until(ExpectedConditions.presenceOfElementLocated(By.id("checkout-delivery-step")));
        openCheckoutStepIfNeeded("checkout-delivery-step");

        // Wait until delivery radios exist (actual options rendered)
        By deliveryRadios = By.cssSelector("#checkout-delivery-step input[type='radio'][name^='delivery_option']");
        wait.until(d -> d.findElements(deliveryRadios).size() > 0);

        // Find the matching option by checking the label text (or container text)
        WebElement chosenLabel = null;

        for (WebElement radio : driver.findElements(deliveryRadios)) {
            String id = radio.getAttribute("id");
            if (id == null || id.isBlank())
                continue;

            // Label tied to the radio
            By labelBy = By.cssSelector("#checkout-delivery-step label[for='" + id + "']");
            if (driver.findElements(labelBy).isEmpty())
                continue;

            WebElement label = driver.findElement(labelBy);
            String text = label.getText().replace("\n", " ").trim();

            // Sometimes the label text is short; container holds the full carrier name
            String containerText = label.findElement(By.xpath("./ancestor::*[self::div or self::li][1]"))
                    .getText().replace("\n", " ").trim();

            if (text.contains(shipping) || containerText.contains(shipping)) {
                chosenLabel = label;
                break;
            }
        }

        if (chosenLabel == null) {
            throw new AssertionError("Could not find shipping option containing: " + shipping +
                    " (inside #checkout-delivery-step).");
        }

        safeClick(chosenLabel);

        // Continue delivery step
        By confirmBtn = By.cssSelector("#checkout-delivery-step button[name='confirmDeliveryOption']");
        if (exists(confirmBtn)) {
            safeClick(wait.until(ExpectedConditions.elementToBeClickable(confirmBtn)));
        } else {
            // fallback button selector
            By continueBtn = By
                    .cssSelector("#checkout-delivery-step button.continue, #checkout-delivery-step button.btn-primary");
            safeClick(wait.until(ExpectedConditions.elementToBeClickable(continueBtn)));
        }

        // Next step should be payment
        wait.until(ExpectedConditions.presenceOfElementLocated(By.id("checkout-payment-step")));
    }

    private void openCheckoutStepIfNeeded(String stepId) {
        WebElement step = driver.findElement(By.id(stepId));

        // If collapsed, clicking the title usually opens it
        boolean isOpen = step.getAttribute("class") != null &&
                (step.getAttribute("class").contains("-current") ||
                        step.getAttribute("class").contains("-reachable"));

        if (!isOpen) {
            By title = By.cssSelector("#" + stepId + " .step-title, #" + stepId + " .step-edit");
            if (exists(title)) {
                safeClick(driver.findElement(title));
            }
        }
    }

    private boolean exists(By by) {
        return !driver.findElements(by).isEmpty();
    }

    private void safeClick(WebElement el) {
        try {
            wait.until(ExpectedConditions.visibilityOf(el));
            el.click();
        } catch (Exception ignored) {
            ((JavascriptExecutor) driver).executeScript("arguments[0].scrollIntoView({block:'center'});", el);
            ((JavascriptExecutor) driver).executeScript("arguments[0].click();", el);
        }
    }

    @And("I choose payment {string}")
    public void iChoosePayment(String payment) {
        // Wait for the payment step container (tag can be section/div, so use CSS)
        By paymentStep = By.cssSelector("#checkout-payment-step");
        WebElement step = wait.until(ExpectedConditions.presenceOfElementLocated(paymentStep));

        ((JavascriptExecutor) driver).executeScript(
                "arguments[0].scrollIntoView({block:'center'});", step);

        // Wait until payment options are actually rendered
        wait.until(d -> !d.findElements(By.cssSelector("#checkout-payment-step .payment-options label")).isEmpty()
                || !d.findElements(By.cssSelector("#checkout-payment-step label[for^='payment-option-']")).isEmpty());

        String p = payment.trim().toLowerCase();

        // Try to find by label text (robust)
        List<WebElement> labels = driver.findElements(
                By.cssSelector(
                        "#checkout-payment-step .payment-options label, #checkout-payment-step label[for^='payment-option-']"));

        WebElement chosen = null;
        for (WebElement l : labels) {
            String t = l.getText().replace("\n", " ").trim().toLowerCase();
            if (t.contains(p)) {
                chosen = l;
                break;
            }
        }

        // Fallback for bank wire by module name (if text lookup fails)
        if (chosen == null && p.contains("bank")) {
            List<WebElement> wireInputs = driver.findElements(
                    By.cssSelector("#checkout-payment-step input[data-module-name*='wire']"));
            if (!wireInputs.isEmpty()) {
                String id = wireInputs.get(0).getAttribute("id");
                chosen = driver.findElement(By.cssSelector("#checkout-payment-step label[for='" + id + "']"));
            }
        }

        if (chosen == null) {
            throw new AssertionError("Payment option not found: " + payment);
        }

        // Click (label click is usually the reliable one)
        safeClick(chosen);

        // Verify selected (optional but recommended)
        String forId = chosen.getAttribute("for");
        if (forId != null && !forId.isBlank()) {
            wait.until(ExpectedConditions.elementToBeSelected(By.id(forId)));
        }
    }

    @And("I apply the promo code {string} if provided")
    public void iApplyThePromoCodeIfProvided(String promoCode) {
        if (promoCode == null || promoCode.trim().isEmpty()) {
            return;
        }

        // 1. Click "Have a promo code?" link
        By promoLink = By.cssSelector(".promo-code-button .collapse-button");
        clickRobust(promoLink);

        // 2. Type code
        By promoInput = By.cssSelector("input[name='discount_name']");
        wait.until(ExpectedConditions.visibilityOfElementLocated(promoInput));
        type(promoInput, promoCode);

        // 3. Click "Add"
        By addButton = By.cssSelector(".promo-code form button[type='submit']");
        clickRobust(addButton);
    }

    // ---------- Then ----------
    @Then("the final total should be {string}")
    public void theFinalTotalShouldBe(String expectedTotal) {
        double expected = parsePrice(expectedTotal);

        // More robust total selectors for PS classic checkout summary
        By total = By.cssSelector(
                ".cart-summary-line.cart-total .value," +
                        "#js-checkout-summary .cart-total .value," +
                        ".cart-detailed-totals .cart-total .value");

        String totalText = wait.until(ExpectedConditions.presenceOfElementLocated(total)).getText();
        double actual = parsePrice(totalText);

        Assertions.assertEquals(expected, actual, 0.01, "Final total price mismatch. UI=" + totalText);
    }

    @Then("the discount condition {string} should appear in the summary")
    public void theDiscountConditionShouldAppearInTheSummary(String discountCondition) {
        if ("None".equalsIgnoreCase(discountCondition)) {
            boolean hasDiscountLine = exists(By.cssSelector("#cart-subtotal-discount")) ||
                    exists(By.cssSelector(".cart-summary-line.cart-discount")) ||
                    driver.getPageSource().toLowerCase().contains("discount");

            // “discount” יכול להופיע גם בטקסט כללי; לכן העדיפות היא על אלמנטים.
            Assertions.assertFalse(
                    exists(By.cssSelector("#cart-subtotal-discount, .cart-summary-line.cart-discount")),
                    "Expected NO discount line, but discount element exists.");
            return;
        }

        Assertions.fail("Unsupported discountCondition in this scenario: " + discountCondition);
    }

    // ---------- Helpers ----------
    private void searchAndSelectProduct(String productName) {
        driver.get(BASE_URL);

        By searchInput = By.cssSelector("#search_widget input[name='s'], input[name='s']");
        WebElement input = wait.until(ExpectedConditions.presenceOfElementLocated(searchInput));
        input.clear();
        input.sendKeys(productName);
        input.sendKeys(Keys.ENTER);

        // Open first product result
        By firstResult = By.cssSelector(".product-title a, .product-description a");
        clickRobust(firstResult);

        // Ensure we are on a product page
        wait.until(ExpectedConditions.presenceOfElementLocated(By.cssSelector("body#product, #product")));
    }

    private void waitUntilCartHasAtLeastOneItem() {
        By modal = By.cssSelector("#blockcart-modal");
        By modalProceedBtn = By.cssSelector("#blockcart-modal a.btn.btn-primary");

        // Wait until the Prestashop add-to-cart modal is visible
        wait.until(ExpectedConditions.visibilityOfElementLocated(modal));

        // Wait until the "Proceed to checkout" button inside the modal is
        // visible/clickable
        wait.until(ExpectedConditions.elementToBeClickable(modalProceedBtn));
    }

    private void clickRobust(By locator) {
        WebElement el = wait.until(ExpectedConditions.elementToBeClickable(locator));

        // Scroll into view (avoids click intercept/overlay issues)
        ((JavascriptExecutor) driver).executeScript("arguments[0].scrollIntoView({block:'center'});", el);

        try {
            el.click();
        } catch (WebDriverException e) {
            // Fallback: JavaScript click
            ((JavascriptExecutor) driver).executeScript("arguments[0].click();", el);
        }
    }

    private void click(By locator) {
        WebElement el = wait.until(ExpectedConditions.presenceOfElementLocated(locator));
        try {
            // try normal click without requiring "clickable" (prestashop overlays can break
            // it)
            el.click();
        } catch (Exception e) {
            // JS fallback
            ((JavascriptExecutor) driver).executeScript("arguments[0].scrollIntoView({block:'center'});", el);
            ((JavascriptExecutor) driver).executeScript("arguments[0].click();", el);
        }
    }

    private void type(By locator, String text) {
        WebElement el = wait.until(ExpectedConditions.presenceOfElementLocated(locator));
        el.clear();
        el.sendKeys(text);
    }

    private void setCheckbox(By locator, boolean shouldBeChecked) {
        WebElement cb = wait.until(ExpectedConditions.presenceOfElementLocated(locator));
        if (cb.isSelected() != shouldBeChecked) {
            try {
                cb.click();
            } catch (ElementClickInterceptedException e) {
                ((JavascriptExecutor) driver).executeScript("arguments[0].click();", cb);
            }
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
        if (text == null)
            return 0.0;
        String cleaned = text.replaceAll("[^0-9,\\.]", "");
        if (cleaned.contains(",") && !cleaned.contains("."))
            cleaned = cleaned.replace(",", ".");
        else if (cleaned.contains(",") && cleaned.contains("."))
            cleaned = cleaned.replace(",", "");
        if (cleaned.isBlank())
            return 0.0;
        return Double.parseDouble(cleaned);
    }
}