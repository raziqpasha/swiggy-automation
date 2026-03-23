package org.uiframework.listeners;

// WHAT: IRetryAnalyzer is a TestNG interface with one method: retry(ITestResult).
// WHY: Implementing this interface lets TestNG call our retry logic on every test failure.
import org.testng.IRetryAnalyzer;

// WHAT: ITestResult carries the failed test's name, method, and exception details.
// WHY: We use result.getName() for logging — tells us which test is being retried.
import org.testng.ITestResult;

import org.apache.logging.log4j.Logger;
import org.apache.logging.log4j.LogManager;

/**
 * WHAT IS THIS CLASS:
 *   RetryAnalyzer tells TestNG to automatically re-run a failed test up to MAX_RETRY times.
 *
 * WHY WE USE IT:
 *   Automation tests on live websites (like Swiggy) can fail due to network delays,
 *   slow page loads, or intermittent UI glitches — not real product bugs.
 *   Retrying gives these "flaky" tests a second chance before marking them failed.
 *
 * HOW IT WORKS:
 *   TestNG calls retry() after each failure. If retry() returns true, TestNG runs
 *   the test again. If it returns false, the test is marked as FAILED permanently.
 *
 * NOTE — Max Retries:
 *   Set MAX_RETRY = 2 (not 3). Two retries = 3 total attempts.
 *   More retries = slower pipelines. 2 is the industry standard for flaky web tests.
 *
 * KEY CONCEPT — IRetryAnalyzer interface:
 *   Definition: A TestNG contract requiring one method: boolean retry(ITestResult result).
 *   Return true = run again. Return false = give up and mark failed.
 *   TestNG creates a NEW instance of this class per test method — retryCount resets correctly.
 */
public class RetryAnalyzer implements IRetryAnalyzer {

    private static final Logger log = LogManager.getLogger(RetryAnalyzer.class);

    // WHAT: Tracks how many retries have been attempted for the current test.
    // WHY: Instance variable — TestNG creates one RetryAnalyzer per test, so this resets per test.
    private int retryCount = 0;

    // WHAT: Maximum number of retries before permanently marking the test as failed.
    // WHY: final + static = class-level constant that all instances share but cannot change.
    private static final int MAX_RETRY = 2;

    /**
     * WHAT: Called by TestNG after each test failure. Return true to retry, false to fail.
     * WHY:  The retry decision is: "have we used up all our attempts?" If not, retry.
     *
     * @param result The ITestResult of the failed test.
     * @return true if test should be retried, false if it should be marked as failed.
     */
    @Override
    public boolean retry(ITestResult result) {
        if (retryCount < MAX_RETRY) {
            retryCount++;
            log.warn("Retrying test '{}' — Attempt {}/{}", result.getName(), retryCount, MAX_RETRY);

            // WHAT: Returning true tells TestNG to run this test method one more time.
            // WHY: TestNG will call the @BeforeMethod → @Test → @AfterMethod cycle again.
            return true;
        }

        log.error("Test '{}' failed after {} retries — marking as FAILED", result.getName(), MAX_RETRY);

        // WHAT: Returning false tells TestNG to stop retrying and record the test as failed.
        // WHY: We've exhausted the allowed retries — this is a genuine failure, not flakiness.
        return false;
    }
}