package org.uiframework.driver;

// WHAT: WebDriver is the core Selenium interface that controls the browser.
// WHY: Every browser action (click, navigate, find) goes through this interface.
import org.openqa.selenium.WebDriver;

// WHAT: ChromeDriver launches and controls Google Chrome browser.
// WHY: Swiggy tests run on Chrome — this class creates the actual browser instance.
import org.openqa.selenium.chrome.ChromeDriver;

// WHAT: ChromeOptions lets us configure Chrome behavior before launch.
// WHY: We need anti-bot flags so Swiggy doesn't block our automation.
import org.openqa.selenium.chrome.ChromeOptions;

// WHAT: EdgeDriver and EdgeOptions — same pattern as Chrome but for Microsoft Edge.
// WHY: Framework must support multiple browsers, not just Chrome.
import org.openqa.selenium.edge.EdgeDriver;
import org.openqa.selenium.edge.EdgeOptions;

// WHAT: FirefoxDriver and FirefoxOptions — same pattern for Mozilla Firefox.
// WHY: Gives testers flexibility to run tests on Firefox without code changes.
import org.openqa.selenium.firefox.FirefoxDriver;
import org.openqa.selenium.firefox.FirefoxOptions;

// WHAT: JavascriptExecutor lets us run raw JavaScript inside the browser.
// WHY: We need JS to hide the webdriver flag that sites like Swiggy detect.
import org.openqa.selenium.JavascriptExecutor;

// WHAT: Arrays utility to build Java List from varargs for ChromeOptions.
// WHY: ChromeOptions.setExperimentalOption() needs a List, not an array.
import java.util.Arrays;

// WHAT: PropertiesReader reads config values like browser name from data.properties.
// WHY: Keeps browser choice outside the code — testers change the file, not the code.
import org.uiframework.Utils.PropertiesReader;

// WHAT: Logger records what the driver is doing at runtime.
// WHY: Helps debug browser launch failures without reading source code.
import org.apache.logging.log4j.Logger;
import org.apache.logging.log4j.LogManager;

/**
 * WHAT IS THIS CLASS:
 *   DriverManager is the single place responsible for creating, storing,
 *   and destroying WebDriver instances.
 *
 * WHY WE USE IT:
 *   Without a central manager, every test would create its own driver,
 *   leading to browser leaks and parallel execution conflicts.
 *
 * HOW IT WORKS:
 *   ThreadLocal<WebDriver> stores one driver per thread, so parallel tests
 *   each get their own browser without interfering with each other.
 *
 * KEY CONCEPT — ThreadLocal:
 *   Definition: A Java class that gives each thread its own independent copy of a variable.
 *   Purpose: When TestNG runs tests in parallel (thread-count="3"), each thread
 *   calls getDriver() and gets ITS OWN browser, not a shared one.
 */
public class DriverManager {

    // WHAT: Logger instance scoped to this class for structured log output.
    // WHY: Shows which browser is being launched during CI pipeline execution.
    private static final Logger log = LogManager.getLogger(DriverManager.class);

    // WHAT: ThreadLocal wraps WebDriver so each parallel thread has its own browser.
    // WHY: Without ThreadLocal, thread-2 could quit the browser thread-1 is still using.
    // CONCEPT — static: Belongs to the class, not an instance — all code shares one ThreadLocal map.
    private static final ThreadLocal<WebDriver> driverThreadLocal = new ThreadLocal<>();

    // WHAT: Returns the WebDriver stored for the current running thread.
    // WHY: Every test class calls this to get "their" browser without passing driver around.
    public static WebDriver getDriver() {
        return driverThreadLocal.get();
    }

    // WHAT: Stores the given WebDriver into the current thread's slot in ThreadLocal.
    // WHY: Called once during @BeforeMethod so the thread owns the browser for the full test.
    private static void setDriver(WebDriver driver) {
        driverThreadLocal.set(driver);
    }

    /**
     * WHAT: Reads browser from config and launches the matching browser.
     * WHY:  A single method that any test setup can call — no browser logic leaks into tests.
     * HOW:  switch-case on the browser string — each case builds options and sets driver.
     */
    public static void initDriver() {
        // WHAT: Read browser value from data.properties file at runtime.
        // WHY: Allows Jenkins to pass -Dbrowser=chrome without touching test code.
        String browser = PropertiesReader.readKey("browser").trim().toLowerCase();
        log.info("Initializing browser: {}", browser);

        switch (browser) {

            case "chrome":
                // WHAT: ChromeOptions is a configuration class for Chrome-specific settings.
                // WHY: We apply anti-detection flags so Swiggy doesn't identify and block the bot.
                ChromeOptions chromeOptions = new ChromeOptions();

                // WHAT: Disables the "AutomationControlled" Blink feature Chrome exposes.
                // WHY: Swiggy and many sites check navigator.webdriver — this hides it.
                chromeOptions.addArguments("--disable-blink-features=AutomationControlled");

                // WHAT: Opens Chrome in maximized window from the start.
                // WHY: Ensures all elements are visible — avoids click failures on small viewports.
                chromeOptions.addArguments("--start-maximized");

                // WHAT: Removes the "Chrome is being controlled by automated software" banner.
                // WHY: Some sites use this flag to detect bots and redirect away.
                chromeOptions.setExperimentalOption("excludeSwitches", Arrays.asList("enable-automation"));

                // WHAT: Disables Chrome's built-in automation extension.
                // WHY: Reduces the bot fingerprint further so target sites behave normally.
                chromeOptions.setExperimentalOption("useAutomationExtension", false);

                // WHAT: Creates ChromeDriver using the configured options above.
                // WHY: This is the moment the actual Chrome browser window opens.
                WebDriver chromeDriver = new ChromeDriver(chromeOptions);

                // WHAT: Cast driver to JavascriptExecutor to run JS in the browser.
                // WHY: We need to overwrite navigator.webdriver before any page loads.
                ((JavascriptExecutor) chromeDriver).executeScript(
                        "Object.defineProperty(navigator, 'webdriver', {get: () => undefined})"
                );

                setDriver(chromeDriver);
                break;

            case "firefox":
                FirefoxOptions firefoxOptions = new FirefoxOptions();

                // WHAT: Starts Firefox maximized just like Chrome.
                // WHY: Consistent viewport across browsers prevents element-not-found errors.
                firefoxOptions.addArguments("--start-maximized");
                setDriver(new FirefoxDriver(firefoxOptions));
                break;

            case "edge":
                EdgeOptions edgeOptions = new EdgeOptions();
                edgeOptions.addArguments("--start-maximized");

                // WHAT: --guest starts Edge without a user profile or stored data.
                // WHY: Prevents cached logins or cookies from affecting test results.
                edgeOptions.addArguments("--guest");
                setDriver(new EdgeDriver(edgeOptions));
                break;

            default:
                // WHAT: Logs a clear error and throws to fail fast — don't silently continue.
                // WHY: A null driver would cause confusing NullPointerExceptions later.
                log.error("Unsupported browser: {}. Check data.properties", browser);
                throw new RuntimeException("Browser not supported: " + browser);
        }

        log.info("Browser launched successfully: {}", browser);
    }

    /**
     * WHAT: Quits the browser and removes the driver from ThreadLocal.
     * WHY:  Forgetting to quit causes zombie browser processes in CI.
     *       Forgetting to remove from ThreadLocal causes memory leaks in thread pools.
     */
    public static void quitDriver() {
        WebDriver driver = getDriver();
        if (driver != null) {
            log.info("Quitting browser and clearing ThreadLocal");

            // WHAT: Closes all browser windows and ends the WebDriver session.
            // WHY: quit() is stronger than close() — it kills the entire browser process.
            driver.quit();

            // WHAT: Removes this thread's entry from the ThreadLocal map.
            // WHY: Prevents memory leak — the old WebDriver object stays in memory otherwise.
            driverThreadLocal.remove();
        }
    }
}