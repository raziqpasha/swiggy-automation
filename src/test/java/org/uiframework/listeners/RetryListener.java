package org.uiframework.listeners;

// WHAT: IAnnotationTransformer is a TestNG interface that intercepts test annotations at runtime.
// WHY: It lets us modify test annotations (like retryAnalyzer) BEFORE tests run — without touching test code.
import org.testng.IAnnotationTransformer;

// WHAT: ITestAnnotation represents the @Test annotation metadata for a test method.
// WHY: We call setRetryAnalyzer() on it to attach RetryAnalyzer to every @Test automatically.
import org.testng.annotations.ITestAnnotation;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;

import org.apache.logging.log4j.Logger;
import org.apache.logging.log4j.LogManager;

/**
 * WHAT IS THIS CLASS:
 *   RetryListener automatically applies RetryAnalyzer to EVERY @Test method
 *   in the entire test suite — without adding retryAnalyzer= to each @Test annotation.
 *
 * WHY WE USE IT:
 *   Without this, you'd have to write @Test(retryAnalyzer = RetryAnalyzer.class) on
 *   every single @Test method. With this listener, it's applied globally and automatically.
 *
 * HOW IT WORKS:
 *   TestNG calls transform() for every @Test it discovers before running.
 *   We call annotation.setRetryAnalyzer() to inject RetryAnalyzer into each test.
 *   Register it in testng.xml — TestNG will invoke it for the entire suite.
 *
 * KEY CONCEPT — IAnnotationTransformer:
 *   Definition: A TestNG listener interface that intercepts annotation processing.
 *   Think of it as a "before-before" hook — runs before TestNG even starts setting up tests.
 *   Useful for: applying retry, groups, timeouts globally without touching test code.
 */
public class RetryListener implements IAnnotationTransformer {

    private static final Logger log = LogManager.getLogger(RetryListener.class);

    /**
     * WHAT: Called by TestNG for each @Test method discovered in the test suite.
     * WHY:  We use this to attach RetryAnalyzer to every test automatically.
     *
     * @param annotation      The @Test annotation for the current test method — we modify this.
     * @param testClass       The class containing the test (null if method-level annotation).
     * @param testConstructor The constructor (null for method-level tests).
     * @param testMethod      The actual @Test method being processed.
     */
    @Override
    public void transform(ITestAnnotation annotation,
                          Class testClass,
                          Constructor testConstructor,
                          Method testMethod) {

        // WHAT: Attaches RetryAnalyzer class to every @Test annotation found in the suite.
        // WHY: This is equivalent to writing retryAnalyzer=RetryAnalyzer.class on every @Test,
        //      but done in one place so we don't pollute every test class.
        annotation.setRetryAnalyzer(RetryAnalyzer.class);

        log.debug("RetryAnalyzer applied to test: {}", testMethod != null ? testMethod.getName() : "unknown");
    }
}