# MindBridge Full-Stack Automated Testing Framework

Centralized Node.js QA, Selenium WebDriver, Appium UiAutomator2, API, Database, Cross-Platform Integration, Security, Performance, Accessibility, Reliability, and AI/RAG testing framework for **MindBridge**.

## Prerequisites
- **Node.js** `>= 18` (`v26.14.0` verified) & **npm**
- **XAMPP** (Apache on port `80` & MySQL on port `3306`)
- **Python 3.12+** (`scikit-learn`, `tensorflow-cpu` for backend AI/RAG & TFLite training)
- **Microsoft Edge** (or Chrome) for headless Selenium
- **Android SDK / ADB** & **Appium 2** (`uiautomator2@3.9.5`) for Android UI automation

## Quick Start
```bash
cd testing
npm install
npm run setup
npm run preflight
npm run seed
npm run verify:coverage
npm run test:all
npm run report
npm run cleanup
```

## Available Commands
- `npm run preflight`: Verify Node, `mindbridge_test` DB, PHP API, Vite web app, APK, ADB, and Appium.
- `npm run seed` / `npm run cleanup`: Seed and clean synthetic QA accounts (`qa_patient@mindbridge.test`, `qa_caregiver@mindbridge.test`) and synthetic test records.
- `npm run verify:coverage`: Verify `>= 400` unique test IDs across all 12 categories (`415` implemented).
- `npm run test:web`, `npm run test:android`, `npm run test:api`, `npm run test:database`, `npm run test:integration`, `npm run test:validation`, `npm run test:auth`, `npm run test:security`, `npm run test:performance`, `npm run test:accessibility`, `npm run test:reliability`, `npm run test:ai`, `npm run test:smoke`.
- `npm run test:all` / `npm run test:failed`: Execute all suites and generate `MASTER_SOFTWARE_TEST_REPORT.xlsx`, `reports/html/index.html`, `reports/json/master-results.json`, `reports/junit/test-results.xml`, and `documentation/DEFECT_REPORT.md`.

## Reports
- **Excel (21 worksheets + formulas)**: `testing/reports/excel/MASTER_SOFTWARE_TEST_REPORT.xlsx`
- **HTML Dashboard**: `testing/reports/html/index.html`
- **JUnit XML**: `testing/reports/junit/test-results.xml`
- **Screenshots**: `testing/reports/screenshots/web/` and `testing/reports/screenshots/android/`
