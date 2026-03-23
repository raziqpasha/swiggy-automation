package org.uiframework.Utils;

// WHAT: JavascriptExecutor is a Selenium interface that allows running JavaScript in the browser.
// WHY: Some elements can't be interacted with normally — JS gives direct browser-level control.
import org.openqa.selenium.JavascriptExecutor;

// WHAT: WebDriver is needed to cast to JavascriptExecutor and to receive it in method parameters.
// WHY: JavascriptExecutor is not standalone — it's cast from an existing WebDriver instance.
import org.openqa.selenium.WebDriver;

// WHAT: WebElement represents the target HTML element for JS scroll and click operations.
// WHY: executeScript("arguments[0]...") passes the WebElement as arguments[0] to JS.
import org.openqa.selenium.WebElement;

import org.apache.logging.log4j.Logger;
import org.apache.logging.log4j.LogManager;
import io.qameta.allure.Step;

/**
 * WHAT IS THIS CLASS:
 *   JavaScriptUtil wraps common JavaScript-based browser operations into reusable methods.
 *
 * WHY WE USE IT:
 *   Normal Selenium clicks fail on elements hidden behind overlays, outside viewport,
 *   or rendered with custom UI components (like Swiggy's Add button).
 *   JS actions bypass these issues.
 *
 * HOW IT WORKS:
 *   Casts WebDriver to JavascriptExecutor (Selenium allows this for any driver that
 *   supports JS). Then passes WebElement as arguments[0] in the script string.
 *
 * KEY CONCEPT — Interface casting:
 *   JavascriptExecutor is an interface. ChromeDriver implements BOTH WebDriver AND
 *   JavascriptExecutor. So: (JavascriptExecutor) driver works at runtime even though
 *   the variable is typed as WebDriver.
 */
public class JavaScriptUtil {

    private static final Logger log = LogManager.getLogger(JavaScriptUtil.class);

    /**
     * WHAT: Scrolls the browser viewport until the target element is centered on screen.
     * WHY:  Elements outside the visible area cannot be clicked — Selenium throws ElementNotInteractable.
     *       Swiggy's cart button is often below the fold and needs scrolling first.
     */
    @Step("Scroll element into view: {element}")
    public static void scrollIntoView(WebDriver driver, WebElement element) {
        log.info("Scrolling element into view");

        // WHAT: arguments[0] refers to the WebElement passed as the second parameter.
        // WHY: This is how Selenium passes Java objects into JavaScript — via arguments array.
        // block:'center' scrolls so the element appears vertically centered on screen.
        ((JavascriptExecutor) driver).executeScript(
                "arguments[0].scrollIntoView({block: 'center', inline: 'nearest'});", element
        );
    }

    /**
     * WHAT: Clicks an element using JavaScript instead of the standard Selenium click.
     * WHY:  Normal click fails when another element (like a banner) is overlapping the target.
     *       JS click fires directly on the DOM node, bypassing any overlay.
     *       Use ONLY as fallback — normal click is preferred as it's more realistic.
     */
    @Step("JavaScript click on element")
    public static void jsClick(WebDriver driver, WebElement element) {
        log.info("Performing JavaScript click");

        // WHAT: arguments[0].click() triggers the DOM click event on the element directly.
        // WHY: Bypasses Selenium's interactability checks — used when element is covered by overlay.
        ((JavascriptExecutor) driver).executeScript("arguments[0].click();", element);
    }

    /**
     * WHAT: Highlights the element with a red border for 2 seconds, then restores the original style.
     * WHY:  Debugging aid — helps visually confirm which element the framework is interacting with.
     *       NOT used in production test runs — only during test development.
     */
    public static void highlightElement(WebDriver driver, WebElement element) {
        log.info("Highlighting element for debug");

        // WHAT: Saves current inline style before we overwrite it.
        // WHY: We restore it after highlighting so the page layout doesn't stay broken.
        String originalStyle = element.getAttribute("style");

        // WHAT: Sets red border on the element to make it visually obvious in the browser.
        // WHY: Useful during local debugging — testers can see exactly which element is targeted.
        ((JavascriptExecutor) driver).executeScript(
                "arguments[0].style.border='3px solid red'", element
        );

        try {
            // WHAT: Waits 2 seconds so the tester can see the highlight before it disappears.
            // WHY: Without this pause, the highlight would flash and disappear instantly.
            Thread.sleep(2000);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        // WHAT: Restores the original inline style after the highlight pause.
        // WHY: Leaves the page in the same state as before — test isolation principle.
        ((JavascriptExecutor) driver).executeScript(
                "arguments[0].setAttribute('style', arguments[1])", element, originalStyle
        );
    }

    /**
     * WHAT: Returns the complete page title as a String.
     * WHY:  Page title validation is a quick smoke check — confirms the right page loaded.
     */
    public static String getPageTitle(WebDriver driver) {
        // WHAT: document.title is a standard DOM property returning the current <title> tag text.
        // WHY: Selenium's driver.getTitle() does the same but this shows the JS pattern.
        return (String) ((JavascriptExecutor) driver).executeScript("return document.title;");
    }
}