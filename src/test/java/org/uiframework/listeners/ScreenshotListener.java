package org.uiframework.listeners;

// WHAT: ITestListener is a TestNG interface with callback methods for test lifecycle events.
// WHY: Implementing it lets us hook into onTestFailure, onTestSuccess, etc. automatically.
import org.testng.ITestListener;

// WHAT: ITestResult holds information about the test that just ran: name, status, exception.
// WHY: We use result.getName() to include the test method name in the screenshot filename.
import org.testng.ITestResult;

// WHAT: WebDriver is needed to cast to TakesScreenshot for capturing the browser image.
// WHY: Screenshot capture requires an active driver instance from DriverManager.
import org.openqa.selenium.WebDriver;

// WHAT: TakesScreenshot is a Selenium interface implemented by all major WebDriver classes.
// WHY: Casting driver to TakesScreenshot gives access to getScreenshotAs() method.
import org.openqa.selenium.TakesScreenshot;

// WHAT: OutputType.FILE tells Selenium to save the screenshot as a temporary File object.
// WHY: We then copy this temp file to our named destination using FileUtils.
import org.openqa.selenium.OutputType;

// WHAT: Allure's API for attaching files (screenshots) directly to the report.
// WHY: Without this, screenshots are saved to disk but NOT shown inside the Allure HTML report.
import io.qameta.allure.Allure;

// WHAT: FileUtils from Apache Commons IO provides a one-line file copy utility.
// WHY: Java's built-in file copy is verbose — FileUtils.copyFile() is simpler and handles IOExceptions.
import org.apache.commons.io.FileUtils;

import org.apache.logging.log4j.Logger;
import org.apache.logging.log4j.LogManager;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;

import static org.uiframework.driver.DriverManager.getDriver;

/**
 * WHAT IS THIS CLASS:
 *   ScreenshotListener captures a browser screenshot whenever a test fails and attaches
 *   it to both the local failure_screenshots folder and the Allure report.
 *
 * WHY WE USE IT:
 *   When a test fails in CI (no screen visible), a screenshot is the only way to see
 *   what the browser showed at the moment of failure. Without this, debugging is guesswork.
 *
 * HOW IT WORKS:
 *   Registered in testng.xml as a <listener>. TestNG calls onTestFailure() automatically
 *   whenever a @Test method throws an assertion error or exception.
 *
 * KEY CONCEPT — ITestListener interface:
 *   Definition: A TestNG interface with default/abstract methods for each test event.
 *   We override only onTestFailure — the other methods have empty default implementations.
 *   Interface purpose: A contract. "Any class implementing ITestListener MUST provide
 *   these methods." TestNG calls them at the right moment automatically.
 */
public class ScreenshotListener implements ITestListener {

    private static final Logger log = LogManager.getLogger(ScreenshotListener.class);

    /**
     * WHAT: Called by TestNG automatically when any @Test method fails (assertion or exception).
     * WHY:  This is the trigger point — we capture the screenshot at the exact moment of failure.
     *
     * KEY CONCEPT — @Override:
     *   Definition: Annotation indicating this method replaces the parent interface's version.
     *   The compiler checks: does ITestListener actually have onTestFailure? Yes → valid override.
     */
    @Override
    public void onTestFailure(ITestResult result) {
        // WHAT: Retrieves the WebDriver for the thread that was running the failed test.
        // WHY: In parallel execution, each thread has its own driver — we must get the right one.
        WebDriver driver = getDriver();

        if (driver == null) {
            log.warn("Driver is null — cannot capture screenshot for: {}", result.getName());
            return;
        }

        // WHAT: Gets the test method name to use in the screenshot filename.
        // WHY: Makes it easy to match screenshots to test failures in the report.
        String testName = result.getName();

        // WHAT: Formats the current timestamp as a readable string for the filename.
        // WHY: Multiple runs of the same test would overwrite each other without a timestamp.
        String timestamp = new SimpleDateFormat("dd-MM-yyyy_HH-mm-ss").format(new Date());

        try {
            // WHAT: Casts driver to TakesScreenshot and captures the full browser image as a File.
            // WHY: getScreenshotAs(FILE) returns a temp file with the screenshot bytes.
            File screenshotTemp = ((TakesScreenshot) driver).getScreenshotAs(OutputType.FILE);

            // WHAT: Creates the destination folder if it doesn't exist yet.
            // WHY: The first test failure creates the folder — subsequent failures reuse it.
            File screenshotDir = new File(System.getProperty("user.dir") + "/failure_screenshots");
            if (!screenshotDir.exists()) {
                screenshotDir.mkdirs();
            }

            // WHAT: Builds the final file path with test name and timestamp.
            // WHY: Unique filename per failure — nothing gets overwritten during a test suite run.
            File screenshotFile = new File(screenshotDir, testName + "_" + timestamp + ".png");

            // WHAT: Copies the temp screenshot to our named destination file.
            // WHY: The temp file may be deleted — copying to our folder ensures it persists.
            FileUtils.copyFile(screenshotTemp, screenshotFile);
            log.info("Screenshot saved: {}", screenshotFile.getAbsolutePath());

            // WHAT: Adds a clickable link in the TestNG HTML report pointing to the screenshot.
            // WHY: TestNG's own report shows a log link so testers can click and view the image.
            org.testng.Reporter.log(
                    "<a href='" + screenshotFile.getAbsolutePath()
                            + "' target='_blank'>View Screenshot</a>"
            );

            // WHAT: Attaches the screenshot PNG as an embedded image inside the Allure report.
            // WHY: In Allure report, the screenshot appears inline in the test failure details panel.
            try (FileInputStream fis = new FileInputStream(screenshotFile)) {
                Allure.addAttachment("Failure Screenshot - " + testName, "image/png", fis, "png");
            }

        } catch (IOException e) {
            log.error("Failed to capture screenshot for test: {}", testName, e);
        }
    }
}