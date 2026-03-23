# Swiggy UI Automation Framework

A fully reusable Selenium + TestNG automation framework for Swiggy's web application.
Supports parallel execution, data-driven testing, Allure reporting, and CI/CD via Jenkins.

---

## Framework Architecture

```
SwiggyAutomation/
├── src/
│   ├── main/java/org/uiframework/
│   │   ├── base/
│   │   │   └── BaseTest.java           ← @BeforeMethod + @AfterMethod (shared by all tests)
│   │   ├── driver/
│   │   │   └── DriverManager.java      ← ThreadLocal WebDriver — parallel-safe browser manager
│   │   ├── pages/
│   │   │   └── SwiggyPage.java         ← Page Object Model for Swiggy order flow
│   │   ├── Utils/
│   │   │   ├── WaitHelperUtil.java     ← All explicit/fluent wait methods
│   │   │   ├── JavaScriptUtil.java     ← JS scroll, JS click, highlight
│   │   │   ├── UtilExcel.java          ← Reads test data from Excel
│   │   │   └── PropertiesReader.java   ← Reads data.properties + env-based URL
│   │   └── listeners/
│   │       ├── ScreenshotListener.java ← Captures screenshot on test failure
│   │       ├── RetryAnalyzer.java      ← Retries flaky tests up to 2 times
│   │       └── RetryListener.java      ← Auto-applies RetryAnalyzer to all @Tests
│   ├── test/java/org/uiframework/test/
│   │   └── SwiggyTest.java             ← Actual test scenarios (data-driven)
│   └── main/resources/
│       ├── data.properties             ← Browser, URLs, wait timeouts
│       └── log4j2.xml                  ← Logging config (console + rolling file)
├── testdata/
│   └── dat.xlsx                        ← Excel test data (testCaseId, food)
├── testng.xml                          ← TestNG suite config (parallel, listeners)
├── Jenkinsfile                         ← CI/CD pipeline definition
└── pom.xml                             ← Maven dependencies and build config
```

---

## Prerequisites

Before running anything, make sure these are installed on your machine:

| Tool | Version | Download |
|------|---------|----------|
| Java JDK | 17 or 21 | https://adoptium.net |
| Maven | 3.9+ | https://maven.apache.org |
| Google Chrome | Latest | https://www.google.com/chrome |
| Git | Any | https://git-scm.com |

Verify installs:
```bash
java -version
mvn -version
git --version
```

---

## Step 1 — Clone and set up the project

```bash
# Clone the repo (or open your existing project folder)
git clone https://github.com/YOUR_USERNAME/YOUR_REPO.git
cd YOUR_REPO

# Download all Maven dependencies (first time takes 2-3 minutes)
mvn dependency:resolve
```

---

## Step 2 — Add test data to Excel

Open `testdata/dat.xlsx` and ensure Sheet1 looks like this:

| testCaseId | food    |
|------------|---------|
| TC001      | biryani |
| TC002      | pizza   |

Row 1 = headers (skipped automatically). Row 2 onwards = test data.

---

## Step 3 — Configure data.properties

Open `src/main/resources/data.properties`:

```properties
browser=chrome          # change to firefox or edge if needed
qa.url=https://www.swiggy.com/
explicitWait=20
fluentPoll=2
```

---

## Step 4 — Run tests locally

```bash
# Run with default settings (browser=chrome, env=qa)
mvn clean test

# Run against a different environment
mvn clean test -Denv=dev

# Run with a different browser
mvn clean test -Dbrowser=firefox

# Run specific test class only
mvn clean test -Dtest=SwiggyTest
```

---

## Step 5 — View Allure report locally

```bash
# Generate the report HTML
mvn allure:report

# Open the report in browser
mvn allure:serve
```

The report opens automatically at http://localhost:PORT and shows:
- Pass/fail per test
- Each @Step as a named step
- Failure screenshots embedded inline
- Retry history

---

## Step 6 — Push code to GitHub (child-friendly guide)

Follow these steps EXACTLY in order:

### 6a. Create a GitHub account
Go to https://github.com and sign up if you don't have an account.

### 6b. Create a new repository on GitHub
1. Click the `+` icon (top right) → "New repository"
2. Repository name: `swiggy-automation`
3. Select: **Private**
4. Do NOT check "Initialize this repository" (we'll push from local)
5. Click **Create repository**
6. GitHub shows you a URL like: `https://github.com/yourname/swiggy-automation.git`
   **Copy this URL — you need it in the next step.**

### 6c. Initialize Git in your project folder
Open terminal/command prompt in your project folder:

```bash
# Step 1: Tell Git this folder is a Git repository
git init

# Step 2: Add all files to be tracked
git add .

# Step 3: Save your first snapshot with a message
git commit -m "Initial commit: Swiggy automation framework"

# Step 4: Rename the default branch to 'main'
git branch -M main

# Step 5: Connect your local repo to GitHub (paste YOUR URL from step 6b)
git remote add origin https://github.com/YOUR_USERNAME/swiggy-automation.git

# Step 6: Push all code to GitHub
git push -u origin main
```

When prompted, enter your GitHub username and password (or personal access token).

**How to create a Personal Access Token (GitHub now requires this instead of password):**
1. GitHub → Settings → Developer Settings → Personal access tokens → Tokens (classic)
2. Generate new token → check `repo` scope → Copy the token
3. Use this token as the "password" when git push asks

### 6d. Verify push worked
Go to `https://github.com/YOUR_USERNAME/swiggy-automation` — you should see all your files.

---

## Step 7 — Set up Jenkins (child-friendly guide)

### 7a. Install Jenkins on your machine

**On Windows:**
1. Download Jenkins LTS from https://www.jenkins.io/download/
2. Run the installer — it installs Jenkins as a Windows service
3. Open browser: `http://localhost:8080`
4. Follow the setup wizard — install "Suggested plugins"

**OR — Run Jenkins with Docker (easier):**
```bash
docker run -p 8080:8080 -p 50000:50000 jenkins/jenkins:lts
```

### 7b. Install required Jenkins plugins
In Jenkins: Manage Jenkins → Plugins → Available plugins

Search and install these:
- `Git` (connects to GitHub)
- `Maven Integration` (runs mvn commands)
- `Allure Jenkins Plugin` (displays Allure reports in Jenkins UI)

### 7c. Configure Maven in Jenkins
Jenkins → Manage Jenkins → Tools → Maven installations:
- Click "Add Maven"
- Name: `Maven3`
- Check "Install automatically" → Select latest 3.9.x
- Save

### 7d. Store your GitHub credentials in Jenkins
Jenkins → Manage Jenkins → Credentials → System → Global credentials → Add Credentials:
- Kind: **Username with password**
- Username: your GitHub username
- Password: your GitHub Personal Access Token (from step 6c)
- ID: `github-credentials` ← this MUST match what's in Jenkinsfile
- Save

### 7e. Create a Jenkins Pipeline job
1. Jenkins Dashboard → New Item
2. Enter name: `swiggy-automation`
3. Select: **Pipeline**
4. Click OK

In the pipeline configuration:
- Scroll to "Pipeline" section
- Definition: **Pipeline script from SCM**
- SCM: **Git**
- Repository URL: `https://github.com/YOUR_USERNAME/swiggy-automation.git`
- Credentials: select `github-credentials`
- Branch Specifier: `*/main`
- Script Path: `Jenkinsfile`
- Save

### 7f. Run the pipeline
1. Click **Build Now** on your pipeline job
2. Click the build number (e.g., `#1`) → **Console Output** to see live logs
3. Wait for all stages to complete

### 7g. View results in Jenkins
After the build:
- **Test Results**: Click "Test Result" link — shows pass/fail per test method
- **Allure Report**: Click "Allure Report" link — interactive report with steps and screenshots
- **Artifacts**: Click "Build Artifacts" — download screenshots and logs

---

## Parallel Execution

Tests run in parallel automatically. Configure in `testng.xml`:

```xml
<suite name="Suite" parallel="methods" thread-count="3">
```

- `parallel="methods"` → each @Test runs in its own thread
- `thread-count="3"` → max 3 browsers open simultaneously
- ThreadLocal in DriverManager ensures each thread gets its own browser

---

## Adding a New Page / Feature

1. Create a new Page Object: `src/main/java/org/uiframework/pages/NewPage.java`
2. Add locators as `private final By` fields
3. Add action methods with `@Step` annotations and `WaitHelperUtil` calls
4. Create a test class extending `BaseTest`
5. Add the class to `testng.xml` under `<classes>`

---

## Common Issues & Fixes

| Problem | Fix |
|---------|-----|
| `data.properties not found` | Run Maven from the project root directory |
| `Sheet 'Sheet1' not found` | Check dat.xlsx exists in testdata/ folder |
| Browser not opening | Check `browser=chrome` in data.properties |
| Tests pass but no Allure report | Run `mvn allure:report` after `mvn test` |
| Jenkins can't connect to GitHub | Verify credentials ID matches `github-credentials` |
| Parallel tests interfering | Ensure you're using `DriverManager.getDriver()` not a shared variable |