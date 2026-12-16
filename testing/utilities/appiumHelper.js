const fs = require('fs');
const path = require('path');
const axios = require('axios');
const { remote } = require('webdriverio');
const { config } = require('../config/env');

const SCREENSHOT_DIR = path.resolve(__dirname, '../reports/screenshots/android');

class BlockedTestError extends Error {
  constructor(message) {
    super(message);
    this.name = 'BlockedTestError';
    this.isBlocked = true;
  }
}

async function checkAppiumReady() {
  try {
    const res = await axios.get(`${config.appiumServerUrl}/status`, { timeout: 2500 });
    return res.status === 200 && Boolean(res.data && res.data.value && res.data.value.ready);
  } catch {
    return false;
  }
}

async function createAndroidDriver() {
  const ready = await checkAppiumReady();
  if (!ready) {
    throw new BlockedTestError(
      `BLOCKED: Appium server not reachable at ${config.appiumServerUrl}. Start Appium with UiAutomator2 driver to execute Android UI tests.`
    );
  }
  return remote({
    hostname: '127.0.0.1',
    port: 4723,
    path: '/',
    logLevel: 'error',
    connectionRetryTimeout: 20000,
    connectionRetryCount: 0,
    capabilities: {
      platformName: 'Android',
      'appium:automationName': 'UiAutomator2',
      'appium:deviceName': config.androidDeviceName,
      'appium:app': config.androidAppPath,
      'appium:appPackage': config.androidPackage,
      'appium:appActivity': config.androidActivity,
      'appium:noReset': true,
      'appium:newCommandTimeout': 120
    }
  });
}

async function saveAndroidScreenshot(driver, testId, label = 'screen') {
  if (!driver) return null;
  try {
    fs.mkdirSync(SCREENSHOT_DIR, { recursive: true });
    const safeLabel = String(label).replace(/[^a-zA-Z0-9_-]/g, '-').slice(0, 40);
    const filename = `${testId}-${safeLabel}.png`;
    const fullPath = path.join(SCREENSHOT_DIR, filename);
    await driver.saveScreenshot(fullPath);
    return `reports/screenshots/android/${filename}`;
  } catch {
    return null;
  }
}

module.exports = { BlockedTestError, checkAppiumReady, createAndroidDriver, saveAndroidScreenshot };
