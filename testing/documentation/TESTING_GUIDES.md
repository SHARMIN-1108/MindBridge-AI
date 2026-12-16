# MindBridge — Testing Guides (Selenium, Appium, API, DB, Performance, Security, CI/CD)

## 1. Execution Guide (`TEST_EXECUTION_GUIDE.md`)
Run `npm run preflight`, `npm run seed`, `npm run verify:coverage`, `npm run test:all`, `npm run report`, and `npm run cleanup` inside `testing/`.

## 2. Selenium WebDriver (`SELENIUM_TESTING_GUIDE.md`)
Uses `selenium-webdriver@4.27.0` with headless Microsoft Edge (`BROWSER=edge`, `HEADLESS=true`) and Page Objects in `page-objects/web/`. Screenshots are saved to `reports/screenshots/web/`.

## 3. Appium Android (`APPIUM_TESTING_GUIDE.md`)
Uses Appium `2.19.0` + `uiautomator2@3.9.5` + `webdriverio@9.4.2` targeting `com.example.mindbridge` (`.MainActivity`) on `49YPDEPVRKSC69EA`. When an Appium UiAutomator2 session cannot start (e.g. missing JDK/device lock), tests record `BLOCKED` honestly without fabricating passes.

## 4. API & Database (`API_TESTING_GUIDE.md` / `DATABASE_TESTING_GUIDE.md`)
API tests use Axios with Bearer authentication and save sanitized evidence in `reports/json/`. Database tests use `mysql2` against isolated `mindbridge_test` with transaction commit/rollback and cleanup.

## 5. Performance & Security (`PERFORMANCE_TESTING_GUIDE.md` / `SECURITY_ASSESSMENT.md`)
Performance uses bounded `autocannon` (`1–5` connections, `2s` windows) saving `reports/performance/*.json`. Security performs non-destructive static/config/IDOR/SQLi verification saving `reports/security/security-findings.json`.

## 6. GitHub Actions (`GITHUB_ACTIONS_GUIDE.md`)
9 workflows in `.github/workflows/` cover Smoke, Web Selenium, Android Appium, Backend API, Database/Integration, Security, Performance (manual/scheduled), Full Regression, and Consolidated Reporting.
