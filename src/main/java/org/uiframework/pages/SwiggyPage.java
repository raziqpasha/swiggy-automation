package org.uiframework.pages;

// WHAT: WebDriver is the Selenium browser control interface passed into every page class.
// WHY: Page classes need the driver to find elements and perform actions on the browser.
import org.openqa.selenium.WebDriver;

// WHAT: WebElement represents any HTML element on the page (button, input, div, etc.).
// WHY: Returned from find operations — we call .click(), .sendKeys(), .getText() on it.
import org.openqa.selenium.WebElement;

// WHAT: By is the locator strategy — holds xpath, css, id etc. as an object.
// WHY: Storing locators as By fields (not strings) makes them reusable and refactorable.
import org.openqa.selenium.By;

// WHAT: Keys provides special keyboard constants like ENTER, TAB, ESCAPE.
// WHY: Swiggy's search requires pressing ENTER after typing — Keys.ENTER does this.
import org.openqa.selenium.Keys;

// WHAT: WaitHelperUtil provides all explicit wait methods used before element interactions.
// WHY: Swiggy is a dynamic SPA — every action must wait for the element to be ready first.
import org.uiframework.Utils.WaitHelperUtil;

// WHAT: JavaScriptUtil provides scroll and JS click for elements that resist normal interaction.
// WHY: Swiggy's cart link is sometimes below the fold and needs scrolling before clicking.
import org.uiframework.Utils.JavaScriptUtil;

import org.apache.logging.log4j.Logger;
import org.apache.logging.log4j.LogManager;
import io.qameta.allure.Step;

/**
 * WHAT IS THIS CLASS:
 *   SwiggyPage implements the Page Object Model (POM) for the Swiggy food ordering flow.
 *   It encapsulates all locators and actions for: search → add item → view cart → validate.
 *
 * WHY WE USE IT:
 *   Without POM, every test would contain raw xpaths and findElement calls scattered
 *   across multiple test methods. If Swiggy's UI changes one xpath, you'd fix it in
 *   every test. With POM, you fix it in ONE place — here.
 *
 * HOW IT WORKS:
 *   Constructor receives WebDriver. Locators are stored as private By fields.
 *   Methods wrap the UI actions with proper waits before each interaction.
 *   Tests call high-level methods like searchItem("biryani") — no locators in tests.
 *
 * KEY CONCEPT — Page Object Model (POM):
 *   Definition: A design pattern where each screen/page has its own Java class.
 *   The class holds: (1) locators as fields, (2) actions as methods.
 *   Tests only call the methods — never touch locators directly.
 *   Benefit: One UI change = one file to update, no matter how many tests use that page.
 */
public class SwiggyPage {

    private static final Logger log = LogManager.getLogger(SwiggyPage.class);

    // WHAT: The WebDriver instance for this page — set once via constructor.
    // WHY: All methods in this class use the same driver passed from the test.
    private final WebDriver driver;

    // =========================================================================
    // LOCATORS — stored as By fields, not raw strings
    // WHY: If a locator changes, update it here once. All methods using it update automatically.
    // =========================================================================

    // WHAT: Locator for the initial search trigger div on Swiggy's homepage.
    // WHY: Swiggy shows a clickable div first, then reveals the actual input field.
    private final By searchTrigger = By.xpath("//div[text()='Search for restaurant, item or more']");

    // WHAT: Locator for the actual search input that appears after clicking searchTrigger.
    // WHY: Two-step search: click the div → wait → type in the input.
    private final By searchInput = By.xpath("//input[@placeholder='Search for restaurants and food']");

    // WHAT: Locator for the first "Add" button in search results.
    // WHY: After searching, results show food items each with their own Add button.
    // NOTE: Using [1] picks the first result — stable enough for demo purposes.
    private final By firstAddButton = By.xpath("(//div[text()='Add'])[2]");

    // WHAT: Locator for the "Continue" button that appears when adding item from a different restaurant.
    // WHY: Swiggy shows this popup if the cart has items from another restaurant.
    private final By continueButton = By.xpath("//span[text()='Continue']");

    // WHAT: Locator for "Add Item to cart" button shown in item customization popup.
    // WHY: Some items show a size/customization popup before being added to cart.
    private final By addItemToCartButton = By.xpath("//span[text()='Add Item to cart']");

    // WHAT: Locator for the cart link in the header that takes user to checkout.
    // WHY: CSS selector is more stable than xpath for navigation elements.
    private final By cartLink = By.cssSelector("a[href='/checkout']");

    // WHAT: Locator for the cart total validation element on the checkout page.
    // WHY: Used for assertion — confirms the order amount is displayed after adding items.
    private final By cartTotal = By.cssSelector("div[class='_2h0kv']");

    // =========================================================================
    // CONSTRUCTOR
    // =========================================================================

    /**
     * WHAT: Constructor receives the WebDriver from the test and stores it.
     * WHY:  POM classes should NOT create their own driver — they receive it from outside.
     *       This is called Dependency Injection — the caller controls the driver lifecycle.
     *
     * KEY CONCEPT — Constructor:
     *   Definition: A special method that runs when "new SwiggyPage(driver)" is called.
     *   Purpose: Initializes the page object with the driver it needs to function.
     */
    public SwiggyPage(WebDriver driver) {
        this.driver = driver;
    }

    // =========================================================================
    // PAGE ACTIONS — each method = one user action on the page
    // =========================================================================

    /**
     * WHAT: Clicks the search trigger and types the food item into the search box.
     * WHY:  Swiggy needs a click to reveal the input — skipping it leaves the input hidden.
     */
    @Step("Search for food item: {item}")
    public void searchItem(String item) {
        log.info("Searching for: {}", item);

        // WHAT: Waits for the search trigger div to appear, then clicks it.
        // WHY: The trigger activates the search mode and reveals the real input field.
        WaitHelperUtil.waitForVisible(driver, searchTrigger).click();

        // WHAT: Waits for the real input field, types the search term, then presses ENTER.
        // WHY: ENTER triggers the search — without it, results won't load.
        WaitHelperUtil.waitForVisible(driver, searchInput).sendKeys(item, Keys.ENTER);

        log.info("Search submitted for: {}", item);
    }

    /**
     * WHAT: Clicks the first Add button in the search results list.
     * WHY:  Adds the first food item to the cart to proceed with the order flow.
     */
    @Step("Click Add button for first result")
    public void clickAdd() {
        log.info("Clicking Add button on first search result");

        // WHAT: Uses fluent wait because search results load slowly after the ENTER key press.
        // WHY: FluentWait polls every 2 seconds — gives the result list time to fully render.
        WaitHelperUtil.fluentWaitForVisible(driver, firstAddButton).click();
    }

    /**
     * WHAT: Handles the "Continue" popup that Swiggy shows when cart has items from another restaurant.
     * WHY:  Without handling this, the test fails if the user's cart already has items.
     *       The try-catch makes it optional — if popup doesn't appear, test continues normally.
     */
    @Step("Handle restaurant conflict popup if present")
    public void handleContinuePopupIfPresent() {
        try {
            // WHAT: Short wait — we don't want to wait the full explicit timeout if popup isn't there.
            // WHY: Using a fresh wait with 3 seconds prevents slowing down every test run.
            WaitHelperUtil.waitForClickable(driver, continueButton).click();
            log.info("Continue popup handled");
        } catch (Exception e) {
            // WHAT: If the popup doesn't appear, this exception is caught and test continues.
            // WHY: Not every test run will have a conflicting cart — this is an optional step.
            log.info("No restaurant conflict popup appeared — continuing normally");
        }
    }

    /**
     * WHAT: Handles the item customization popup if Swiggy shows it after clicking Add.
     * WHY:  Some items (like biryani) have size options — Swiggy shows "Add Item to cart" popup.
     *       Without handling this, the item never gets added and the test fails.
     */
    @Step("Handle add-item popup if present")
    public void handleAddItemPopupIfPresent() {
        try {
            WaitHelperUtil.waitForClickable(driver, addItemToCartButton).click();
            log.info("Add Item to cart popup handled");
        } catch (Exception e) {
            log.info("No Add Item popup appeared — item added directly");
        }
    }

    /**
     * WHAT: Scrolls to the cart link, waits until it's clickable, then clicks it.
     * WHY:  Swiggy's cart button appears at the bottom of the screen — it needs scrolling.
     *       Using scroll + clickable wait + JS click fallback makes this robust.
     */
    @Step("Open cart / go to checkout")
    public void openCart() {
        log.info("Navigating to cart");

        // WHAT: Waits for the cart anchor tag to be present in the DOM first.
        // WHY: The cart link may not be in the DOM until an item is added successfully.
        WaitHelperUtil.waitForPresence(driver, cartLink);

        // WHAT: Finds the element and scrolls it into viewport center before clicking.
        // WHY: Clicking an off-screen element throws ElementNotInteractableException.
        WebElement cartElement = driver.findElement(cartLink);
        JavaScriptUtil.scrollIntoView(driver, cartElement);

        // WHAT: Waits until the element is visible AND enabled before attempting click.
        // WHY: After scrolling, the element becomes interactable — this confirms it.
        WaitHelperUtil.waitForClickable(driver, cartLink);

        try {
            // WHAT: Standard Selenium click — preferred because it fires real browser events.
            cartElement.click();
        } catch (Exception e) {
            // WHAT: Fallback to JS click only if standard click throws an exception.
            // WHY: Some Swiggy UI components intercept clicks — JS bypasses those intercepts.
            log.warn("Standard click failed, falling back to JS click: {}", e.getMessage());
            JavaScriptUtil.jsClick(driver, cartElement);
        }

        log.info("Cart opened");
    }

    /**
     * WHAT: Reads and returns the cart total text shown on the checkout page.
     * WHY:  Used in test assertions to confirm the correct item/amount is in the cart.
     *
     * @return The visible text of the cart total element.
     */
    @Step("Get cart total text for validation")
    public String getCartTotal() {
        log.info("Reading cart total text");

        // WHAT: Waits for the cart total element to appear, then reads its text content.
        // WHY: Checkout page loads asynchronously — getText() on absent element returns empty/throws.
        String text = WaitHelperUtil.waitForVisible(driver, cartTotal).getText();
        log.info("Cart total text: {}", text);
        return text;
    }
}