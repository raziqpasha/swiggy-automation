package org.uiframework.Utils;

// WHAT: XSSFWorkbook is Apache POI's class for reading .xlsx (Excel 2007+) files.
// WHY: Java has no built-in Excel support — POI is the industry-standard library for this.
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

// WHAT: XSSFSheet represents one tab/sheet inside the workbook.
// WHY: Test data is organized in named sheets — we pick the right sheet by name.
import org.apache.poi.xssf.usermodel.XSSFSheet;

// WHAT: XSSFRow represents a single row of cells in the sheet.
// WHY: We iterate row by row to read test data entries.
import org.apache.poi.xssf.usermodel.XSSFRow;

// WHAT: XSSFCell represents a single cell value — string, number, boolean, etc.
// WHY: Each cell holds one test data field (e.g., testCaseId or food item name).
import org.apache.poi.xssf.usermodel.XSSFCell;

// WHAT: CellType enum identifies the data type stored in a cell (STRING, NUMERIC, BLANK).
// WHY: Without type checking, calling getStringCellValue() on a numeric cell throws an exception.
import org.apache.poi.ss.usermodel.CellType;

// WHAT: FileInputStream opens the Excel file on disk so POI can read its bytes.
// WHY: XSSFWorkbook constructor requires an InputStream — FileInputStream provides it.
import java.io.FileInputStream;

import org.apache.logging.log4j.Logger;
import org.apache.logging.log4j.LogManager;

/**
 * WHAT IS THIS CLASS:
 *   UtilExcel reads test data from an Excel file and returns it as a 2D Object array
 *   that TestNG's @DataProvider can use directly.
 *
 * WHY WE USE IT:
 *   Hardcoding test data like "biryani" in test code means tests break when data changes.
 *   Externalizing to Excel means the QA team updates the spreadsheet — no code change needed.
 *
 * HOW IT WORKS:
 *   Reads row 0 as header (skipped), rows 1..N as data.
 *   Returns Object[][] where each row is one test iteration.
 *
 * KEY CONCEPT — Object[][]:
 *   Definition: A 2D array where each inner array is the parameters for one test run.
 *   Example: {{"TC001","biryani"}, {"TC002","pizza"}} runs the test twice with different food.
 */
public class UtilExcel {

    private static final Logger log = LogManager.getLogger(UtilExcel.class);

    /**
     * WHAT: Reads all rows from the named sheet and returns them as a 2D Object array.
     * WHY:  TestNG @DataProvider expects Object[][] — this method produces exactly that format.
     *
     * @param sheetName  The Excel sheet tab name to read from (e.g., "Sheet1").
     * @return           2D Object array: rows = test iterations, columns = parameters per test.
     * @throws Exception If file not found or sheet name is wrong — fail clearly.
     */
    public static Object[][] readExcelData(String sheetName) throws Exception {
        // WHAT: Constructs the absolute path to the Excel file in the testdata/ folder.
        // WHY: Relative paths break depending on where Maven is run from — absolute is reliable.
        String filePath = System.getProperty("user.dir") + "/testdata/dat.xlsx";
        log.info("Reading Excel from: {} | Sheet: {}", filePath, sheetName);

        // WHAT: Opens the file as a stream and loads the entire workbook into memory.
        // WHY: POI needs the full file in memory to parse the XML inside .xlsx format.
        try (FileInputStream fis = new FileInputStream(filePath);
             XSSFWorkbook workbook = new XSSFWorkbook(fis)) {

            // WHAT: Selects the worksheet by its tab name from the workbook.
            // WHY: Excel files can have multiple sheets — we need the specific test data sheet.
            XSSFSheet sheet = workbook.getSheet(sheetName);

            if (sheet == null) {
                throw new RuntimeException("Sheet '" + sheetName + "' not found in " + filePath);
            }

            // WHAT: getPhysicalNumberOfRows() counts rows that actually have data (not empty rows).
            // WHY: Avoids iterating blank rows at the bottom of the sheet.
            int totalRows = sheet.getPhysicalNumberOfRows();

            // WHAT: Reads column count from the header row (row 0) to know the data shape.
            // WHY: All rows have the same number of columns — header row defines the schema.
            int totalCols = sheet.getRow(0).getPhysicalNumberOfCells();

            log.info("Rows (excluding header): {} | Columns: {}", totalRows - 1, totalCols);

            // WHAT: Allocates the result array — one row per data row (skipping header row 0).
            // WHY: Object[][] lets us store both String and numeric cell values generically.
            Object[][] data = new Object[totalRows - 1][totalCols];

            // WHAT: Loop starts at row index 1, skipping row 0 (the header row).
            // WHY: Row 0 contains column names like "testCaseId", "food" — not actual test data.
            for (int rowIndex = 1; rowIndex < totalRows; rowIndex++) {
                XSSFRow row = sheet.getRow(rowIndex);

                for (int colIndex = 0; colIndex < totalCols; colIndex++) {
                    XSSFCell cell = row.getCell(colIndex);

                    // WHAT: Stores the cell value as a safe String regardless of its original type.
                    // WHY: Test parameters are always used as Strings in tests — no type mismatch.
                    data[rowIndex - 1][colIndex] = getCellValueAsString(cell);
                }
            }

            log.info("Excel data loaded successfully: {} test rows", data.length);
            return data;
        }
    }

    /**
     * WHAT: Converts any cell type to a String so all data is uniform.
     * WHY:  Excel cells can be STRING, NUMERIC (numbers, dates), BOOLEAN, or BLANK.
     *       Calling getStringCellValue() on a NUMERIC cell throws an exception.
     *       This method handles all types safely.
     */
    private static String getCellValueAsString(XSSFCell cell) {
        if (cell == null) {
            return "";
        }

        // WHAT: getCellType() returns the enum value for what kind of data is in the cell.
        // WHY: We use switch to handle each type correctly without runtime exceptions.
        switch (cell.getCellType()) {

            case STRING:
                // WHAT: getStringCellValue() returns the raw text in a string cell.
                return cell.getStringCellValue().trim();

            case NUMERIC:
                // WHAT: getNumericCellValue() returns a double — we format it without trailing ".0".
                // WHY: A cell with value 1 would return "1.0" without this formatting.
                double numericValue = cell.getNumericCellValue();
                if (numericValue == Math.floor(numericValue)) {
                    return String.valueOf((long) numericValue);
                }
                return String.valueOf(numericValue);

            case BOOLEAN:
                // WHAT: getBooleanCellValue() returns true/false — convert to String.
                return String.valueOf(cell.getBooleanCellValue());

            case BLANK:
                return "";

            default:
                // WHAT: toString() is a safe fallback for FORMULA and other exotic cell types.
                return cell.toString();
        }
    }
}