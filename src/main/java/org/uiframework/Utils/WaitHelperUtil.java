package org.uiframework.Utils;

// WHAT: WebDriver is passed into every wait method so it knows which browser to watch.
// WHY: WaitHelperUtil is stateless — it doesn't store a driver, it receives one per call.
import org.openqa.selenium.WebDriver;

// WHAT: WebElement represents a single HTML element found on a page (button, input, div).
// WHY: Some wait methods return the element so the caller can immediately interact with it.
import org.openqa.selenium.WebElement;

// WHAT: By is Selenium's locator strategy class — holds xpath, css, id, etc.
// WHY: Every wait method accepts a By so callers pass their locator, not the found element.
import org.openqa.selenium.By;

// WHAT: WebDriverWait pauses execution until a condition becomes true or timeout expires.
// WHY: Modern SPAs like Swiggy load elements asynchronously — without waits, clicks fail.
import org.openqa.selenium.support.ui.WebDriverWait;

// WHAT: ExpectedConditions provides pre-built conditions like visibilityOfElementLocated.
// WHY: Avoids writing custom polling logic — Selenium's built-in conditions cover all common cases.
import org.openqa.selenium.support.ui.ExpectedConditions;

// WHAT: FluentWait gives finer control: custom polling interval and ignored exceptions.
// WHY: For slow-loading elements, we can poll every 500ms instead of the default 500ms.
import org.openqa.selenium.support.ui.FluentWait;

// WHAT: NoSuchElementException is thrown when an element isn't found in the DOM yet.
// WHY: FluentWait needs to know which exceptions to swallow during polling.
import org.openqa.selenium.NoSuchElementException;

// WHAT: Duration represents a time value in seconds/millis for configuring wait timeouts.
// WHY: WebDriverWait and FluentWait both accept Duration objects, not raw integers.
import java.time.Duration;

// WHAT: Logger and LogManager are Log4j2 classes for structured runtime logging.
// WHY: Helps trace which wait triggered, and how long it waited, during test failures.
import org.apache.logging.log4j.Logger;
import org.apache.logging.log4j.LogManager;

// WHAT: @Step annotation from Allure marks this method as a named step in the HTML report.
// WHY: In Allure report, each wait shows as a named step — makes report human-readable.
import io.qameta.allure.Step;

/**
 * WHAT IS THIS CLASS:
 *   WaitHelperUtil centralizes all Selenium wait strategies in one reusable utility class.
 *
 * WHY WE USE IT:
 *   Without this class, every Page Object would have its own WebDriverWait with hardcoded
 *   timeouts. Changing the timeout would require editing dozens of files.
 *
 * HOW IT WORKS:
 *   All methods are static — no object creation needed.
 *   Timeout values are read from data.properties, so they can be changed without touching code.
 *
 * KEY CONCEPT — static methods:
 *   Definition: Methods that belong to the class itself, not to an instance of the class.
 *   Purpose: SwiggyPage can call WaitHelperUtil.waitForVisible(driver, by) directly
 *   without doing: new WaitHelperUtil().waitForVisible(...).
 */
public class WaitHelperUtil {

    // WHAT: Logger named after this class for identifying wait-related log entries.
    // WHY: When a test times out, the log shows exactly which wait method failed.
    private static final Logger log = LogManager.getLogger(WaitHelperUtil.class);

    // WHAT: Reads the explicit wait timeout once and stores it to avoid re-reading on every call.
    // WHY: PropertiesReader.readKey() opens a file — calling it once is efficient.
    private static final int EXPLICIT_WAIT = Integer.parseInt(PropertiesReader.readKey("explicitWait"));

    // WHAT: Reads the fluent wait polling interval from config.
    // WHY: Separates polling frequency from timeout — both are tunable without code changes.
    private static final int FLUENT_POLL = Integer.parseInt(PropertiesReader.readKey("fluentPoll"));

    /**
     * WHAT: Waits until the element matching the locator is visible in the browser viewport.
     * WHY:  Elements can be present in the DOM but hidden — visible check ensures it's interactable.
     * RETURNS: WebElement so the caller can chain: WaitHelperUtil.waitForVisible(...).click()
     *
     * CONCEPT — visibilityOfElementLocated:
     *   Waits for: element exists in DOM AND has non-zero size AND is displayed.
     *   Difference from presence: presence only checks DOM, not visibility.
     */
    @Step("Wait for element to be visible: {locator}")
    public static WebElement waitForVisible(WebDriver driver, By locator) {
        log.info("Waiting for visibility of: {}", locator);

        // WHAT: WebDriverWait polls the browser every 500ms until condition is true or timeout.
        // WHY: Inline creation is fine here — the wait object is lightweight and short-lived.
        WebDriverWait wait = new WebDriverWait(driver, Duration.ofSeconds(EXPLICIT_WAIT));

        // WHAT: until() blocks execution until visibilityOfElementLocated returns a WebElement.
        // WHY: Returns the element directly so callers don't need a separate findElement() call.
        WebElement element = wait.until(ExpectedConditions.visibilityOfElementLocated(locator));

        log.info("Element is visible: {}", locator);
        return element;
    }

    /**
     * WHAT: Waits until the element is present in the DOM (even if hidden).
     * WHY:  Some elements (e.g., hidden inputs, cart counters) must exist in DOM before we read them.
     *
     * CONCEPT — presenceOfElementLocated vs visibilityOfElementLocated:
     *   presence = element is in HTML source (may be invisible).
     *   visibility = element is in HTML AND shown on screen with actual size.
     */
    @Step("Wait for element presence in DOM: {locator}")
    public static WebElement waitForPresence(WebDriver driver, By locator) {
        log.info("Waiting for DOM presence of: {}", locator);
        WebDriverWait wait = new WebDriverWait(driver, Duration.ofSeconds(EXPLICIT_WAIT));
        return wait.until(ExpectedConditions.presenceOfElementLocated(locator));
    }

    /**
     * WHAT: Waits until the element is visible AND enabled (not greyed out).
     * WHY:  Buttons like "Add to Cart" may appear but be disabled until item is selected.
     *
     * CONCEPT — elementToBeClickable:
     *   Checks: element is displayed AND element is enabled.
     *   Use this instead of waitForVisible when the element can be visible but not interactable.
     */
    @Step("Wait for element to be clickable: {locator}")
    public static WebElement waitForClickable(WebDriver driver, By locator) {
        log.info("Waiting for element to be clickable: {}", locator);
        WebDriverWait wait = new WebDriverWait(driver, Duration.ofSeconds(EXPLICIT_WAIT));
        return wait.until(ExpectedConditions.elementToBeClickable(locator));
    }

    /**
     * WHAT: Fluent wait with configurable polling interval, ignoring NoSuchElementException.
     * WHY:  For slowly-loading elements where default 500ms polling is too aggressive.
     *       For example, restaurant cards that load 2-3 seconds after search results appear.
     *
     * CONCEPT — FluentWait vs WebDriverWait:
     *   WebDriverWait: polls every 500ms, throws immediately on most exceptions.
     *   FluentWait: polls every FLUENT_POLL seconds, ignores NoSuchElementException during polling.
     *   FluentWait is a superset — WebDriverWait actually extends FluentWait internally.
     */
    @Step("Fluent wait for element visibility: {locator}")
    public static WebElement fluentWaitForVisible(WebDriver driver, By locator) {
        log.info("Fluent waiting for: {}", locator);

        // WHAT: FluentWait<WebDriver> is parameterized with WebDriver — it wraps the browser.
        // WHY: The type parameter tells FluentWait what object to pass to the condition lambda.
        FluentWait<WebDriver> fluentWait = new FluentWait<>(driver)
                // WHAT: Total maximum time to keep trying before throwing TimeoutException.
                .withTimeout(Duration.ofSeconds(EXPLICIT_WAIT))
                // WHAT: How often to check the condition — every FLUENT_POLL seconds.
                .pollingEvery(Duration.ofSeconds(FLUENT_POLL))
                // WHAT: During polling, if the element isn't found yet, don't throw — keep waiting.
                .ignoring(NoSuchElementException.class);

        return fluentWait.until(ExpectedConditions.visibilityOfElementLocated(locator));
    }

    /**
     * WHAT: Waits until a given text appears inside the specified element.
     * WHY:  Used for validation — e.g., confirm cart shows "biryani" after adding it.
     *
     * CONCEPT — textToBePresentInElementLocated:
     *   Keeps checking element.getText() until it contains the expected text string.
     *   Case-sensitive. Returns true (boolean), not an element.
     */
    @Step("Wait for text '{text}' in element: {locator}")
    public static void waitForTextPresent(WebDriver driver, By locator, String text) {
        log.info("Waiting for text '{}' in: {}", text, locator);
        WebDriverWait wait = new WebDriverWait(driver, Duration.ofSeconds(EXPLICIT_WAIT));
        wait.until(ExpectedConditions.textToBePresentInElementLocated(locator, text));
        log.info("Text '{}' is present", text);
    }

    /**
     * WHAT: Waits until the element is no longer visible (hidden or removed from DOM).
     * WHY:  Used after dismissing popups — ensures the overlay is gone before next step.
     *
     * CONCEPT — invisibilityOfElementLocated:
     *   Returns true when element is gone from DOM OR is hidden (display:none / visibility:hidden).
     *   Useful for: loading spinners, modal overlays, toast notifications.
     */
    @Step("Wait for element to disappear: {locator}")
    public static void waitForInvisible(WebDriver driver, By locator) {
        log.info("Waiting for element to disappear: {}", locator);
        WebDriverWait wait = new WebDriverWait(driver, Duration.ofSeconds(EXPLICIT_WAIT));
        wait.until(ExpectedConditions.invisibilityOfElementLocated(locator));
        log.info("Element is no longer visible: {}", locator);
    }
}