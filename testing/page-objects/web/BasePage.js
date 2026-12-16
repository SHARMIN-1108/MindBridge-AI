const { By, until, saveWebScreenshot } = require('../../utilities/seleniumDriver');
const { config } = require('../../config/env');

class BasePage {
  constructor(driver) {
    this.driver = driver;
  }

  async open(routePath = '/') {
    const url = `${config.webBaseUrl}${routePath}`;
    await this.driver.get(url);
    await this.driver.wait(
      async () => (await this.driver.executeScript('return document.readyState')) === 'complete',
      config.testTimeout
    );
  }

  async getTitle() {
    return this.driver.getTitle();
  }

  async getCurrentUrl() {
    return this.driver.getCurrentUrl();
  }

  async bodyText() {
    const body = await this.driver.findElement(By.tagName('body'));
    return body.getText();
  }

  async waitForText(text, timeoutMs = 10000) {
    await this.driver.wait(async () => {
      const t = await this.bodyText();
      return t.toLowerCase().includes(text.toLowerCase());
    }, timeoutMs);
  }

  async clickCss(selector) {
    const el = await this.driver.wait(until.elementLocated(By.css(selector)), 10000);
    await this.driver.wait(until.elementIsVisible(el), 10000);
    await el.click();
    return el;
  }

  async typeCss(selector, value) {
    const el = await this.driver.wait(until.elementLocated(By.css(selector)), 10000);
    await this.driver.wait(until.elementIsVisible(el), 10000);
    await el.clear();
    await el.sendKeys(value);
    return el;
  }

  async screenshot(testId, label) {
    return saveWebScreenshot(this.driver, testId, label);
  }

  async countButtons() {
    return (await this.driver.findElements(By.css('button'))).length;
  }

  async countInputs() {
    return (await this.driver.findElements(By.css('input, textarea, select'))).length;
  }
}

module.exports = BasePage;
