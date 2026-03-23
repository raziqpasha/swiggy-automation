package org.uiframework.test;

// WHAT: TestNG annotations for defining test methods, data providers, and listeners.
// WHY: @Test marks a method as a test. @DataProvider feeds data. @Listeners registers hooks.
import org.testng.annotations.DataProvider;
import org.testng.annotations.Listeners;
import org.testng.annotations.Test;

// WHAT: Assert is TestNG's assertion class — fails the test if a condition isn't met.
// WHY: Without assertions, tests always pass even when the feature is broken.
import org.testng.Assert;

// WHAT: BaseTest provides @BeforeMethod (browser launch) and @AfterMethod (browser quit).
// WHY: SwiggyTest extends BaseTest to inherit setup/teardown — no duplication.
import org.uiframework.base.BaseTest;

// WHAT: DriverManager gives access to the current thread's WebDriver instance.
// WHY: We pass driver to SwiggyPage — tests never create their own driver.
import org.uiframework.driver.DriverManager;

// WHAT: SwiggyPage is the Page Object for all Swiggy UI interactions.
// WHY: Test methods stay clean — they call page methods, not raw Selenium commands.
import org.uiframework.pages.SwiggyPage;

// WHAT: UtilExcel reads test data (testCaseId, food) from the Excel file.
// WHY: Data-driven testing — one test method runs for every row in the spreadsheet.
import org.uiframework.Utils.UtilExcel;

// WHAT: ScreenshotListener captures screenshots when tests fail.
// WHY: Attached here so screenshots are automatically captured for ALL tests in this class.
import org.uiframework.listeners.ScreenshotListener;

// WHAT: RetryListener applies RetryAnalyzer to all @Test methods automatically.
// WHY: Retries happen without adding retryAnalyzer= to every @Test annotation.
import org.uiframework.listeners.RetryListener;

import org.apache.logging.log4j.Logger;
import org.apache.logging.log4j.LogManager;

/**
 * WHAT IS THIS CLASS:
 *   SwiggyTest contains the actual test scenarios for the Swiggy food ordering flow.
 *   It uses all framework components: BaseTest, DriverManager, SwiggyPage, Excel data.
 *
 * WHY WE USE IT:
 *   Test classes should ONLY contain: test logic, data providers, and assertions.
 *   All browser setup, waits, locators, retries, and screenshots are in other layers.
 *
 * HOW IT WORKS:
 *   1. TestNG reads testng.xml → finds SwiggyTest.
 *   2. RetryListener applies RetryAnalyzer to testSwiggyOrderFlow.
 *   3. @BeforeMethod (from BaseTest) launches Chrome, navigates to Swiggy.
 *   4. @Test runs with each row from Excel (data-driven).
 *   5. @AfterMethod quits the browser.
 *   6. On failure: ScreenshotListener captures a screenshot and adds it to Allure report.
 *
 * KEY CONCEPT — extends BaseTest:
 *   SwiggyTest inherits setUp() and tearDown() from BaseTest.
 *   TestNG calls inherited @BeforeMethod and @AfterMethod just like they were in SwiggyTest.
 *
 * KEY CONCEPT — @Listeners:
 *   Registers ScreenshotListener and RetryListener specifically for THIS test class.
 *   These listeners are also in testng.xml — registering both ways ensures they always apply.
 */
@Listeners({ScreenshotListener.class, RetryListener.class})
public class SwiggyTest extends BaseTest {

    private static final Logger log = LogManager.getLogger(SwiggyTest.class);

    /**
     * WHAT: Main test scenario — searches for food, adds to cart, and validates cart total.
     * WHY:  This is the critical happy-path flow for Swiggy: search → add → cart → verify.
     *
     * @param testCaseId Unique identifier for this test row (e.g., "TC001") — for logging.
     * @param food       The food item to search and add (e.g., "biryani").
     *
     * KEY CONCEPT — @Test with dataProvider:
     *   dataProvider="excelData" tells TestNG to call the excelData() method and run
     *   this @Test once for each row returned. Two rows in Excel = two test executions.
     */
    @Test(dataProvider = "excelData", description = "Swiggy food order flow — search, add, validate cart")
    public void testSwiggyOrderFlow(String testCaseId, String food) {
        log.info("====== Starting Test: {} | Food: {} ======", testCaseId, food);

        // WHAT: Creates a SwiggyPage object, injecting the current thread's WebDriver.
        // WHY: Page Object Model — all UI actions are in SwiggyPage, not scattered here.
        SwiggyPage swiggyPage = new SwiggyPage(DriverManager.getDriver());

        // STEP 1: Search for the food item
        // WHAT: Triggers the search and submits the food keyword.
        // WHY: Swiggy starts on homepage — we navigate to search results via this method.
        swiggyPage.searchItem(food);

        // STEP 2: Add the first result to cart
        // WHAT: Clicks Add on the first food item in search results.
        swiggyPage.clickAdd();

        // STEP 3: Handle optional popups
        // WHAT: If a "different restaurant" popup appears, click Continue.
        // WHY: Without this, test would get stuck on the popup and fail.
        swiggyPage.handleContinuePopupIfPresent();

        // WHAT: If a customization popup appears, confirm adding the item.
        // WHY: Some items show size/variant selectors — this confirms the selection.
        swiggyPage.handleAddItemPopupIfPresent();

        // STEP 4: Navigate to cart
        // WHAT: Scrolls to and clicks the cart link to go to checkout page.
        swiggyPage.openCart();

        // STEP 5: Validate cart content
        // WHAT: Reads the cart total text shown on the checkout page.
        // WHY: If the text is non-empty, the item was added and the cart rendered correctly.
        String cartText = swiggyPage.getCartTotal();

        log.info("Cart total text for {}: '{}'", testCaseId, cartText);

        // WHAT: Assert that cart total text is not empty — confirms order was added to cart.
        // WHY: An empty cart total means the item wasn't added or the page didn't load correctly.
        // KEY CONCEPT — Assert.assertFalse(isEmpty): Fails test if cartText is blank.
        Assert.assertFalse(
                cartText.isEmpty(),
                "FAIL [" + testCaseId + "]: Cart total text is empty — " + food + " was not added to cart"
        );

        log.info("====== Test PASSED: {} | Cart shows: '{}' ======", testCaseId, cartText);
    }

    /**
     * WHAT: Provides test data from the Excel file to testSwiggyOrderFlow.
     * WHY:  @DataProvider is TestNG's built-in mechanism for data-driven tests.
     *       Each row from Excel becomes one complete test execution with its own pass/fail.
     *
     * RETURNS: Object[][] where each inner array is {testCaseId, food} for one test run.
     *
     * KEY CONCEPT — @DataProvider:
     *   Definition: A TestNG annotation marking a method that returns test data.
     *   The name "excelData" must match the dataProvider="excelData" in @Test.
     *   TestNG automatically pairs the data rows with the test method parameters.
     */
    @DataProvider(name = "excelData")
    public Object[][] provideExcelData() throws Exception {
        // WHAT: Reads all data rows from the "Sheet1" tab of testdata/dat.xlsx.
        // WHY: Centralizes data — QA team updates Excel, tests pick up changes automatically.
        return UtilExcel.readExcelData("Sheet1");
    }
}