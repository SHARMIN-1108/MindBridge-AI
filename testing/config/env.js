const path = require('path');
require('dotenv').config({ path: path.resolve(__dirname, '../.env') });

const config = {
  webBaseUrl: process.env.WEB_BASE_URL || 'http://localhost:5173',
  apiBaseUrl: process.env.API_BASE_URL || 'http://localhost/MindBridge_backend',
  androidAppPath: path.resolve(__dirname, '..', process.env.ANDROID_APP_PATH || '../app/build/outputs/apk/debug/app-debug.apk'),
  androidPackage: process.env.ANDROID_PACKAGE || 'com.example.mindbridge',
  androidActivity: process.env.ANDROID_ACTIVITY || '.MainActivity',
  appiumServerUrl: process.env.APPIUM_SERVER_URL || 'http://127.0.0.1:4723',
  androidDeviceName: process.env.ANDROID_DEVICE_NAME || '49YPDEPVRKSC69EA',
  androidPlatformVersion: process.env.ANDROID_PLATFORM_VERSION || '15',
  testUserEmail: process.env.TEST_USER_EMAIL || 'qa_patient@mindbridge.test',
  testUserPassword: process.env.TEST_USER_PASSWORD || 'TestPatient!2026',
  testAdminEmail: process.env.TEST_ADMIN_EMAIL || 'qa_caregiver@mindbridge.test',
  testAdminPassword: process.env.TEST_ADMIN_PASSWORD || 'TestCaregiver!2026',
  dbHost: process.env.TEST_DB_HOST || '127.0.0.1',
  dbPort: Number(process.env.TEST_DB_PORT || 3306),
  dbName: process.env.TEST_DB_NAME || 'mindbridge_test',
  dbUser: process.env.TEST_DB_USER || 'root',
  dbPassword: process.env.TEST_DB_PASSWORD || '',
  testTimeout: Number(process.env.TEST_TIMEOUT || 20000),
  browser: (process.env.BROWSER || 'edge').toLowerCase(),
  headless: String(process.env.HEADLESS || 'true').toLowerCase() === 'true',
  allowProduction: String(process.env.ALLOW_PRODUCTION || 'false').toLowerCase() === 'true'
};

function assertSafeTestEnvironment() {
  const isLocalApi = /localhost|127\.0\.0\.1/i.test(config.apiBaseUrl);
  const isLocalWeb = /localhost|127\.0\.0\.1/i.test(config.webBaseUrl);
  const isTestDb = /test/i.test(config.dbName);
  if (!config.allowProduction && (!isLocalApi || !isLocalWeb || !isTestDb)) {
    throw new Error(
      `SAFETY STOP: Refusing to run against non-isolated target (web=${config.webBaseUrl}, api=${config.apiBaseUrl}, db=${config.dbName})`
    );
  }
}

module.exports = { config, assertSafeTestEnvironment };
