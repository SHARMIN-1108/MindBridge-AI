const BasePage = require('./BasePage');
const { By } = require('../../utilities/seleniumDriver');

class CareWebPage extends BasePage {
  async openRoute(route) {
    await this.open(route);
  }

  async getHeadingText() {
    const h = await this.driver.findElements(By.css('h1, h2'));
    return h.length > 0 ? h[0].getText() : '';
  }

  async countButtons() {
    return (await this.driver.findElements(By.css('button'))).length;
  }

  async countInputs() {
    return (await this.driver.findElements(By.css('input, textarea, select'))).length;
  }

  async hasHorizontalOverflow() {
    return this.driver.executeScript(
      'return document.documentElement.scrollWidth > window.innerWidth + 2;'
    );
  }
}

module.exports = { CareWebPage };
