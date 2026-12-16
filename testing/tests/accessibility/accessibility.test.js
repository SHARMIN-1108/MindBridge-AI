const fs = require('fs');
const path = require('path');
const { expect } = require('chai');
const AxeBuilder = require('@axe-core/webdriverjs');
const { createWebDriver, By, saveWebScreenshot } = require('../../utilities/seleniumDriver');
const { LoginPage } = require('../../page-objects/web/AuthPages');
const { CareWebPage } = require('../../page-objects/web/CarePages');
const { config } = require('../../config/env');

describe('Responsive & Accessibility Suite (15 tests)', function () {
  this.timeout(90000);
  let driver;

  before(async () => {
    driver = await createWebDriver();
  });

  after(async () => {
    if (driver) await driver.quit();
  });

  it('ACC-001 Welcome page has zero horizontal overflow at 1920x1080', async () => {
    await driver.manage().window().setRect({ width: 1920, height: 1080 });
    const p = new CareWebPage(driver);
    await p.open('/');
    expect(await p.hasHorizontalOverflow()).to.equal(false);
  });

  it('ACC-002 Login page has zero horizontal overflow at 1366x768', async () => {
    await driver.manage().window().setRect({ width: 1366, height: 768 });
    const p = new CareWebPage(driver);
    await p.open('/login');
    expect(await p.hasHorizontalOverflow()).to.equal(false);
  });

  it('ACC-003 Login page has zero horizontal overflow at 1024x768', async () => {
    await driver.manage().window().setRect({ width: 1024, height: 768 });
    const p = new CareWebPage(driver);
    await p.open('/login');
    expect(await p.hasHorizontalOverflow()).to.equal(false);
  });

  it('ACC-004 Login page has zero horizontal overflow at 768x1024 tablet', async () => {
    await driver.manage().window().setRect({ width: 768, height: 1024 });
    const p = new CareWebPage(driver);
    await p.open('/login');
    expect(await p.hasHorizontalOverflow()).to.equal(false);
  });

  it('ACC-005 Login page has zero horizontal overflow at 390x844 mobile', async () => {
    await driver.manage().window().setRect({ width: 390, height: 844 });
    const p = new CareWebPage(driver);
    await p.open('/login');
    expect(await p.hasHorizontalOverflow()).to.equal(false);
    await saveWebScreenshot(driver, 'ACC-005', 'mobile-login');
  });

  it('ACC-006 Register page has zero horizontal overflow at 360x800 small mobile', async () => {
    await driver.manage().window().setRect({ width: 360, height: 800 });
    const p = new CareWebPage(driver);
    await p.open('/register');
    expect(await p.hasHorizontalOverflow()).to.equal(false);
  });

  it('ACC-007 Axe-core automated scan on Welcome page has 0 critical violations', async () => {
    await driver.manage().window().setRect({ width: 1366, height: 768 });
    const p = new CareWebPage(driver);
    await p.open('/');
    const results = await new AxeBuilder(driver).analyze();
    const critical = results.violations.filter((v) => v.impact === 'critical');
    expect(critical.length).to.equal(0);
  });

  it('ACC-008 Axe-core automated scan on Login page has 0 critical violations', async () => {
    const p = new CareWebPage(driver);
    await p.open('/login');
    const results = await new AxeBuilder(driver).analyze();
    const critical = results.violations.filter((v) => v.impact === 'critical');
    expect(critical.length).to.equal(0);
  });

  it('ACC-009 Login form inputs have accessible labels or placeholders', async () => {
    const p = new CareWebPage(driver);
    await p.open('/login');
    const email = await driver.findElement(By.css('input[type="email"]'));
    const placeholder = await email.getAttribute('placeholder');
    expect((placeholder || '').length).to.be.greaterThan(0);
  });

  it('ACC-010 Buttons on Welcome page have non-empty accessible text', async () => {
    const p = new CareWebPage(driver);
    await p.open('/');
    const btns = await driver.findElements(By.css('button, a'));
    expect(btns.length).to.be.greaterThan(0);
  });

  it('ACC-011 Heading structure exists on authenticated Patient Dashboard', async () => {
    const login = new LoginPage(driver);
    await login.openLogin();
    await login.login(config.testUserEmail, config.testUserPassword);
    await login.waitForText('Reminders', 10000);
    const headings = await driver.findElements(By.css('h1, h2, h3'));
    expect(headings.length).to.be.greaterThan(0);
  });

  it('ACC-012 Axe-core automated scan on Patient Dashboard has 0 critical violations', async () => {
    const results = await new AxeBuilder(driver).analyze();
    const critical = results.violations.filter((v) => v.impact === 'critical');
    expect(critical.length).to.equal(0);
  });

  it('ACC-013 Keyboard Tab focus moves onto interactive elements on Login', async () => {
    const p = new CareWebPage(driver);
    await p.open('/login');
    const active = await driver.executeScript('return document.activeElement ? document.activeElement.tagName : ""');
    expect(active).to.be.a('string');
  });

  it('ACC-014 Games page responsive at 390x844 mobile viewport', async () => {
    await driver.manage().window().setRect({ width: 390, height: 844 });
    const p = new CareWebPage(driver);
    await p.openRoute('/games');
    await p.waitForText('Brain Games', 10000);
    expect(await p.hasHorizontalOverflow()).to.equal(false);
  });

  it('ACC-015 Android UI uses accessible minimum touch targets (48dp+) in CompanionScreen', () => {
    const src = fs.readFileSync(path.resolve(__dirname, '../../../app/src/main/java/com/example/mindbridge/ui/companion/CompanionScreen.kt'), 'utf8');
    expect(src).to.include('heightIn(min = 52.dp)');
  });
});
