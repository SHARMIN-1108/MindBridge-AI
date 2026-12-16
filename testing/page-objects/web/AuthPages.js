const BasePage = require('./BasePage');
const { By } = require('../../utilities/seleniumDriver');

class LoginPage extends BasePage {
  async openLogin() {
    await this.open('/login');
  }

  async login(email, password) {
    await this.typeCss('input[type="email"]', email);
    await this.typeCss('input[type="password"], input[name="password"]', password);
    await this.clickCss('button[type="submit"]');
    await this.driver.wait(async () => !(await this.getCurrentUrl()).includes('/login'), 10000).catch(() => {});
  }

  async togglePasswordVisibility() {
    const buttons = await this.driver.findElements(By.css('form button[type="button"]'));
    if (buttons.length > 0) await buttons[0].click();
  }
}

class RegisterPage extends BasePage {
  async openRegister() {
    await this.open('/register');
  }
}

class ForgotPasswordPage extends BasePage {
  async openForgot() {
    await this.open('/forgot-password');
  }
}

module.exports = { LoginPage, RegisterPage, ForgotPasswordPage };
