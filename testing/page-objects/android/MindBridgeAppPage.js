const { saveAndroidScreenshot } = require('../../utilities/appiumHelper');

class MindBridgeAppPage {
  constructor(driver) {
    this.driver = driver;
  }

  async getCurrentPackage() {
    return this.driver.getCurrentPackage();
  }

  async getPageSource() {
    return this.driver.getPageSource();
  }

  async findByText(text) {
    return this.driver.$(`android=new UiSelector().textContains("${text}")`);
  }

  async findByDesc(desc) {
    return this.driver.$(`android=new UiSelector().descriptionContains("${desc}")`);
  }

  async tapTextIfVisible(text) {
    const el = await this.findByText(text);
    if (await el.isDisplayed()) {
      await el.click();
      return true;
    }
    return false;
  }

  async screenshot(testId, label) {
    return saveAndroidScreenshot(this.driver, testId, label);
  }
}

module.exports = { MindBridgeAppPage };
