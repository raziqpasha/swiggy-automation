package org.uiframework.Utils;

// WHAT: FileInputStream opens a file on disk so Properties can read it.
// WHY: Properties.load() needs an InputStream — FileInputStream bridges disk file to Java stream.
import java.io.FileInputStream;

// WHAT: IOException is the checked exception thrown if the file cannot be opened or read.
// WHY: Java forces us to handle it — we wrap it in RuntimeException to fail fast with a clear message.
import java.io.IOException;

// WHAT: Properties is Java's built-in class for reading key=value config files.
// WHY: data.properties follows the key=value format that Properties understands natively.
import java.util.Properties;

// WHAT: Logger for recording which properties file was loaded and which keys were read.
// WHY: In CI, if a key is missing, the log shows exactly what was attempted.
import org.apache.logging.log4j.Logger;
import org.apache.logging.log4j.LogManager;

/**
 * WHAT IS THIS CLASS:
 *   PropertiesReader loads data.properties once and provides static methods to
 *   read any config value by key, including environment-aware URL switching.
 *
 * WHY WE USE IT:
 *   Hard-coding values like browser="chrome" or url="https://..." in test code
 *   is fragile. This class externalizes all config so tests never need to change
 *   when environments change.
 *
 * HOW IT WORKS:
 *   The static block runs ONCE when the class is first loaded by Java.
 *   After that, readKey() and getURL() just look up already-loaded data.
 *
 * KEY CONCEPT — static block:
 *   Definition: A block of code inside a class marked with "static {}" that runs
 *   exactly once when the class is loaded into memory by the JVM.
 *   Purpose: Perfect for one-time initialization like loading a file.
 */
public class PropertiesReader {

    private static final Logger log = LogManager.getLogger(PropertiesReader.class);

    // WHAT: Holds all key=value pairs from data.properties after the static block runs.
    // WHY: Static + final means it's shared across all threads and can't be reassigned.
    private static final Properties properties = new Properties();

    // WHAT: Static initializer — runs once when PropertiesReader class is first used.
    // WHY: Load the file once at startup instead of on every readKey() call (performance + safety).
    static {
        // WHAT: Builds an absolute path to the properties file using the project root directory.
        // WHY: System.getProperty("user.dir") returns the folder Maven runs from — works on all OSes.
        String propertiesPath = System.getProperty("user.dir")
                + "/src/main/resources/data.properties";

        log.info("Loading properties from: {}", propertiesPath);

        try (FileInputStream fis = new FileInputStream(propertiesPath)) {
            // WHAT: Parses the file and populates the properties map with all key=value pairs.
            // WHY: After this, readKey("browser") will return "chrome" without re-reading the file.
            properties.load(fis);
            log.info("Properties loaded successfully");

        } catch (IOException e) {
            // WHAT: Wraps the checked IOException in RuntimeException to propagate it clearly.
            // WHY: If the properties file is missing, every test will fail — fail loudly at startup.
            log.error("FATAL: Cannot load data.properties from {}", propertiesPath);
            throw new RuntimeException("Failed to load data.properties: " + e.getMessage(), e);
        }
    }

    /**
     * WHAT: Returns the value for the given key from data.properties.
     * WHY:  Central access point — all code reads config through this method.
     * THROWS: RuntimeException if the key doesn't exist, so misconfiguration fails immediately.
     */
    public static String readKey(String key) {
        // WHAT: Looks up the key in the loaded properties map.
        // WHY: Returns null if key doesn't exist — we check and throw to avoid silent failures.
        String value = properties.getProperty(key);

        if (value == null || value.trim().isEmpty()) {
            log.error("Key '{}' not found in data.properties", key);
            throw new RuntimeException("Missing config key: '" + key + "' in data.properties");
        }

        return value.trim();
    }

    /**
     * WHAT: Returns the correct URL for the current test environment (qa/dev/uat).
     * WHY:  Tests should run against different servers without changing code —
     *       just pass -Denv=dev in Maven command or Jenkins pipeline.
     *
     * HOW:  Reads "env" from Java System Properties (set via Maven -D flag).
     *       Defaults to "qa" if not set. Constructs key like "qa.url" and reads it.
     *
     * KEY CONCEPT — System.getProperty():
     *   Definition: Reads a JVM-level property set with -Dkey=value at runtime.
     *   Example: mvn test -Denv=dev → System.getProperty("env") returns "dev".
     */
    public static String getURL() {
        // WHAT: Read "env" from JVM args, default to "qa" if not provided.
        // WHY: Jenkins pipeline passes -Denv=qa or -Denv=dev — no code change needed.
        String env = System.getProperty("env", "qa");

        if (env == null || env.trim().isEmpty()) {
            env = "qa";
        }

        // WHAT: Constructs the config key by combining env + ".url" (e.g., "qa.url").
        // WHY: data.properties has "qa.url", "dev.url", "uat.url" — this selects the right one.
        String urlKey = env.trim().toLowerCase() + ".url";
        log.info("Environment: {} | URL key: {}", env, urlKey);

        return readKey(urlKey);
    }
}