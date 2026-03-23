package org.uiframework.base;

// WHAT: WebDriver is the Selenium interface representing a browser session.
// WHY: BaseTest must access the driver to navigate to the URL before each test.
import org.openqa.selenium.WebDriver;

// WHAT: TestNG lifecycle annotations — control what runs before/after each test.
// WHY: @BeforeMethod and @AfterMethod are the hook points for setup and teardown.
import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeMethod;

// WHAT: DriverManager handles all browser creation and destruction centrally.
// WHY: BaseTest delegates driver work to DriverManager — it shouldn't know HOW a browser starts.
import org.uiframework.driver.DriverManager;

// WHAT: PropertiesReader reads the URL and other config from data.properties.
// WHY: BaseTest needs the URL to navigate to before every test runs.
import org.uiframework.Utils.PropertiesReader;

// WHAT: Logger records setup and teardown lifecycle events.
// WHY: Helps identify which test caused a launch failure in CI logs.
import org.apache.logging.log4j.Logger;
import org.apache.logging.log4j.LogManager;

/**
 * WHAT IS THIS CLASS:
 *   BaseTest is the parent class for every test class in the framework.
 *   It owns @BeforeMethod (launch browser + navigate) and @AfterMethod (quit browser).
 *
 * WHY WE USE IT:
 *   Without a base class, every test class would duplicate setup/teardown code.
 *   Inheritance means: fix this once here, all tests get the fix.
 *
 * HOW IT WORKS:
 *   Every test class extends BaseTest. TestNG calls @BeforeMethod automatically
 *   before each @Test method, and @AfterMethod automatically after each @Test.
 *
 * KEY CONCEPT — extends (Inheritance):
 *   Definition: Java keyword meaning "inherit everything from the parent class."
 *   Purpose: SwiggyTest extends BaseTest → SwiggyTest automatically runs
 *   setUp() before each test and tearDown() after, without writing them again.
 */
public class BaseTest {

    // WHAT: Logger scoped to BaseTest for lifecycle log messages.
    // WHY: Distinguishes setup logs from test-step logs when reading CI output.
    private static final Logger log = LogManager.getLogger(BaseTest.class);

    /**
     * WHAT: @BeforeMethod runs before EVERY @Test method in any subclass.
     * WHY:  Ensures every test starts with a fresh browser pointed at the right URL.
     * HOW:  Calls DriverManager to launch browser, then navigates to configured URL.
     *
     * KEY CONCEPT — @BeforeMethod:
     *   Definition: TestNG annotation that marks a method to run before each test.
     *   alwaysRun=true means it runs even if a group filter would normally skip it.
     */
    @BeforeMethod(alwaysRun = true)
    public void setUp() {
        log.info("===== Setting up browser for test =====");

        // WHAT: Creates a new browser instance for the current thread.
        // WHY: Each test must start clean — a leftover state from the previous test would corrupt results.
        DriverManager.initDriver();

        // WHAT: Reads the URL based on the current environment (qa/dev/uat).
        // WHY: Keeps test code environment-agnostic — switch env in properties, not in code.
        String url = PropertiesReader.getURL();
        log.info("Navigating to: {}", url);

        // WHAT: Opens the target URL in the newly launched browser.
        // WHY: All Swiggy tests need to start from the homepage.
        DriverManager.getDriver().get(url);
    }

    /**
     * WHAT: @AfterMethod runs after EVERY @Test method — pass, fail, or skip.
     * WHY:  Guarantees the browser is always closed, preventing process accumulation in CI.
     * HOW:  Delegates to DriverManager.quitDriver() which also cleans up ThreadLocal.
     *
     * KEY CONCEPT — @AfterMethod:
     *   Definition: TestNG annotation marking a method to run after each test.
     *   alwaysRun=true ensures teardown runs even when the test itself threw an exception.
     */
    @AfterMethod(alwaysRun = true)
    public void tearDown() {
        log.info("===== Tearing down browser after test =====");

        // WHAT: Calls DriverManager to quit the browser and clean up ThreadLocal.
        // WHY: If we don't quit here, 50 parallel tests would leave 50 browser processes running.
        DriverManager.quitDriver();
    }
}