const fs = require('fs');
const path = require('path');
const { Builder, By, until } = require('selenium-webdriver');
const edge = require('selenium-webdriver/edge');
const chrome = require('selenium-webdriver/chrome');
const { config } = require('../config/env');

const SCREENSHOT_DIR = path.resolve(__dirname, '../reports/screenshots/web');

async function createWebDriver() {
  fs.mkdirSync(SCREENSHOT_DIR, { recursive: true });
  const browser = config.browser;

  if (browser === 'chrome') {
    const opts = new chrome.Options();
    if (config.headless) opts.addArguments('--headless=new');
    opts.addArguments('--window-size=1366,768', '--no-sandbox', '--disable-dev-shm-usage');
    return new Builder().forBrowser('chrome').setChromeOptions(opts).build();
  }

  const opts = new edge.Options();
  if (config.headless) opts.addArguments('--headless=new');
  opts.addArguments('--window-size=1366,768', '--no-sandbox', '--disable-dev-shm-usage', '--disable-gpu');
  return new Builder().forBrowser('MicrosoftEdge').setEdgeOptions(opts).build();
}

async function saveWebScreenshot(driver, testId, label = 'capture') {
  if (!driver) return null;
  try {
    fs.mkdirSync(SCREENSHOT_DIR, { recursive: true });
    const safeLabel = String(label).replace(/[^a-zA-Z0-9_-]/g, '-').slice(0, 40);
    const filename = `${testId}-${safeLabel}.png`;
    const fullPath = path.join(SCREENSHOT_DIR, filename);
    const data = await driver.takeScreenshot();
    fs.writeFileSync(fullPath, data, 'base64');
    return `reports/screenshots/web/${filename}`;
  } catch {
    return null;
  }
}

async function waitForVisible(driver, locator, timeoutMs = 10000) {
  const el = await driver.wait(until.elementLocated(locator), timeoutMs);
  await driver.wait(until.elementIsVisible(el), timeoutMs);
  return el;
}

module.exports = { createWebDriver, saveWebScreenshot, waitForVisible, By, until };
