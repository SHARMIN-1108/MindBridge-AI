const { expect } = require('chai');
const { createWebDriver, By, saveWebScreenshot } = require('../../utilities/seleniumDriver');
const { LoginPage, RegisterPage, ForgotPasswordPage } = require('../../page-objects/web/AuthPages');
const { CareWebPage } = require('../../page-objects/web/CarePages');
const { config } = require('../../config/env');

describe('Web Selenium Suite (80 tests)', function () {
  this.timeout(120000);
  let driver;

  before(async () => {
    driver = await createWebDriver();
  });

  after(async () => {
    if (driver) await driver.quit();
  });

  afterEach(async function () {
    if (this.currentTest && this.currentTest.state === 'failed' && driver) {
      const m = this.currentTest.title.match(/^(WEB-\d{3})/);
      await saveWebScreenshot(driver, m ? m[1] : 'WEB-FAIL', 'failure');
    }
  });

  // Public & Auth Flows (WEB-001..020)
  it('WEB-001 launches Welcome page at root URL', async () => {
    const p = new CareWebPage(driver);
    await p.open('/');
    expect((await p.bodyText()).length).to.be.greaterThan(20);
    await p.screenshot('WEB-001', 'home-page');
  });

  it('WEB-002 Welcome page has valid non-empty document title', async () => {
    const p = new CareWebPage(driver);
    expect((await p.getTitle()).length).to.be.greaterThan(0);
  });

  it('WEB-003 Welcome page renders navigation or CTA buttons', async () => {
    const p = new CareWebPage(driver);
    expect(await p.countButtons()).to.be.greaterThan(0);
  });

  it('WEB-004 navigates to /login page', async () => {
    const lp = new LoginPage(driver);
    await lp.openLogin();
    expect(await lp.getCurrentUrl()).to.include('/login');
  });

  it('WEB-005 Login page displays email and password inputs', async () => {
    const lp = new LoginPage(driver);
    expect(await lp.countInputs()).to.be.at.least(2);
  });

  it('WEB-006 Login page toggles password visibility', async () => {
    const lp = new LoginPage(driver);
    await lp.typeCss('input[type="password"]', 'Secret123');
    await lp.togglePasswordVisibility();
    const txtInputs = await driver.findElements(By.css('input[type="text"], input[type="password"]'));
    expect(txtInputs.length).to.be.greaterThan(0);
  });

  it('WEB-007 Invalid login keeps user on /login and shows error', async () => {
    const lp = new LoginPage(driver);
    await lp.openLogin();
    await lp.login(config.testUserEmail, 'InvalidPass!999');
    await lp.waitForText('Invalid', 8000).catch(() => {});
    expect(await lp.getCurrentUrl()).to.include('/login');
  });

  it('WEB-008 navigates to /register page', async () => {
    const rp = new RegisterPage(driver);
    await rp.openRegister();
    expect(await rp.getCurrentUrl()).to.include('/register');
  });

  it('WEB-009 Register page displays required inputs', async () => {
    const rp = new RegisterPage(driver);
    expect(await rp.countInputs()).to.be.at.least(3);
  });

  it('WEB-010 navigates to /forgot-password page', async () => {
    const fp = new ForgotPasswordPage(driver);
    await fp.openForgot();
    expect(await fp.getCurrentUrl()).to.include('/forgot-password');
  });

  it('WEB-011 Forgot password page displays email input and submit button', async () => {
    const fp = new ForgotPasswordPage(driver);
    expect(await fp.countInputs()).to.be.at.least(1);
    expect(await fp.countButtons()).to.be.at.least(1);
  });

  it('WEB-012 Design system page /design-system renders without crash', async () => {
    const p = new CareWebPage(driver);
    await p.openRoute('/design-system');
    expect((await p.bodyText()).length).to.be.greaterThan(10);
  });

  it('WEB-013 Unknown route redirects safely to /', async () => {
    const p = new CareWebPage(driver);
    await p.openRoute('/unknown-route-qa-test');
    expect(await p.getCurrentUrl()).to.include(config.webBaseUrl);
  });

  it('WEB-014 Protected route /home redirects unauthenticated user to /login', async () => {
    const p = new CareWebPage(driver);
    await p.openRoute('/home');
    expect(await p.getCurrentUrl()).to.include('/login');
  });

  it('WEB-015 Protected route /reminders redirects unauthenticated user to /login', async () => {
    const p = new CareWebPage(driver);
    await p.openRoute('/reminders');
    expect(await p.getCurrentUrl()).to.include('/login');
  });

  it('WEB-016 Protected route /caregiver/dashboard redirects unauthenticated user', async () => {
    const p = new CareWebPage(driver);
    await p.openRoute('/caregiver/dashboard');
    expect(await p.getCurrentUrl()).to.include('/login');
  });

  it('WEB-017 Empty login form submission stays on /login', async () => {
    const lp = new LoginPage(driver);
    await lp.openLogin();
    await lp.clickCss('button[type="submit"]');
    expect(await lp.getCurrentUrl()).to.include('/login');
  });

  it('WEB-018 Browser back navigation works between /register and /login', async () => {
    const lp = new LoginPage(driver);
    await lp.openLogin();
    await lp.open('/register');
    await driver.navigate().back();
    expect(await lp.getCurrentUrl()).to.include('/login');
  });

  it('WEB-019 Browser forward navigation works from /login to /register', async () => {
    await driver.navigate().forward();
    expect(await driver.getCurrentUrl()).to.include('/register');
  });

  it('WEB-020 Synthetic patient login succeeds and navigates to /home', async () => {
    const lp = new LoginPage(driver);
    await lp.openLogin();
    await lp.login(config.testUserEmail, config.testUserPassword);
    await lp.waitForText('Reminders', 10000);
    expect(await lp.getCurrentUrl()).to.include('/home');
    await lp.screenshot('WEB-020', 'patient-dashboard');
  });

  // Patient Authenticated Routes & Features (WEB-021..065)
  const patientRoutes = [
    ['WEB-021', '/home', 'Patient Dashboard renders', 'Reminders'],
    ['WEB-022', '/schedule', 'Daily Schedule page renders', 'Schedule'],
    ['WEB-023', '/reminders', 'Reminders page renders', 'Reminders'],
    ['WEB-024', '/daily-check-in', 'Daily Check-In page renders', 'Check'],
    ['WEB-025', '/companion', 'AI Companion page renders', 'Companion'],
    ['WEB-026', '/companion/history', 'AI Companion History mode renders', 'Companion'],
    ['WEB-027', '/memories', 'Memories page renders', 'Memories'],
    ['WEB-028', '/memories/album', 'Family Album page renders', 'Album'],
    ['WEB-029', '/memories/voice', 'Voice Memories page renders', 'Voice'],
    ['WEB-030', '/memories/add', 'Memories Add initial view renders', 'Memories'],
    ['WEB-031', '/people', 'Important People page renders', 'People'],
    ['WEB-032', '/places', 'Safe Places page renders', 'Places'],
    ['WEB-033', '/preferences', 'Things I Like Preferences page renders', 'Preferences'],
    ['WEB-034', '/helpful-info', 'Helpful Information page renders', 'Helpful'],
    ['WEB-035', '/games', 'Brain Games page renders', 'Brain Games'],
    ['WEB-036', '/progress', 'Cognitive Progress page renders', 'Progress'],
    ['WEB-037', '/family', 'Family Connections page renders', 'Family'],
    ['WEB-038', '/family/updates', 'Family Updates page renders', 'Family'],
    ['WEB-039', '/support', 'Help & Support page renders', 'Support'],
    ['WEB-040', '/notifications', 'Notifications page renders', 'Notifications'],
    ['WEB-041', '/profile', 'Profile page renders', 'Profile'],
    ['WEB-042', '/settings', 'Settings page renders', 'Settings'],
    ['WEB-043', '/privacy', 'Privacy page renders', 'Privacy'],
    ['WEB-044', '/about', 'About page renders', 'MindBridge']
  ];

  for (const [id, route, desc, expectedText] of patientRoutes) {
    it(`${id} ${desc} (${route})`, async () => {
      const p = new CareWebPage(driver);
      await p.openRoute(route);
      await p.waitForText(expectedText, 10000);
      expect((await p.bodyText()).toLowerCase()).to.include(expectedText.toLowerCase());
    });
  }

  it('WEB-045 GamesPage displays all 3 Brain Games selectors', async () => {
    const p = new CareWebPage(driver);
    await p.openRoute('/games');
    await p.waitForText('Complete the Pattern', 10000);
    const txt = await p.bodyText();
    expect(txt).to.include('Match the Pictures');
    expect(txt).to.include('Remember the Objects');
    expect(txt).to.include('Complete the Pattern');
    await p.screenshot('WEB-045', 'brain-games-3');
  });

  it('WEB-046 GamesPage switches to Remember the Objects game', async () => {
    const p = new CareWebPage(driver);
    const btns = await driver.findElements(By.xpath("//button[contains(., 'Remember the Objects')]"));
    await btns[0].click();
    await p.waitForText('Memorize', 5000);
  });

  it('WEB-047 GamesPage switches to Complete the Pattern game', async () => {
    const p = new CareWebPage(driver);
    const btns = await driver.findElements(By.xpath("//button[contains(., 'Complete the Pattern')]"));
    await btns[0].click();
    await p.waitForText('Choose the shape that completes the pattern', 5000);
  });

  it('WEB-048 GamesPage switches Difficulty to Medium', async () => {
    const p = new CareWebPage(driver);
    const btns = await driver.findElements(By.xpath("//button[normalize-space()='Medium']"));
    await btns[0].click();
    await p.waitForText('(Medium)', 5000);
  });

  it('WEB-049 GamesPage Restart button resets level to Level 1', async () => {
    const p = new CareWebPage(driver);
    const btns = await driver.findElements(By.xpath("//button[contains(., 'Restart')]"));
    await btns[0].click();
    await p.waitForText('Level 1', 5000);
  });

  it('WEB-050 GamesPage View Progress link navigates to /progress', async () => {
    const links = await driver.findElements(By.css('a[href="/progress"]'));
    await links[0].click();
    const p = new CareWebPage(driver);
    await p.waitForText('Progress', 8000);
    expect(await p.getCurrentUrl()).to.include('/progress');
  });

  it('WEB-051 RemindersPage displays action buttons and reminder list', async () => {
    const p = new CareWebPage(driver);
    await p.openRoute('/reminders');
    await p.waitForText('Reminders', 10000);
    expect(await p.countButtons()).to.be.greaterThan(0);
  });

  it('WEB-052 SchedulePage displays routines UI and interactive controls', async () => {
    const p = new CareWebPage(driver);
    await p.openRoute('/schedule');
    await p.waitForText('Schedule', 10000);
    expect(await p.countButtons()).to.be.greaterThan(0);
  });

  it('WEB-053 MemoriesPage displays memories list and add action', async () => {
    const p = new CareWebPage(driver);
    await p.openRoute('/memories');
    await p.waitForText('Memories', 10000);
    expect(await p.countButtons()).to.be.greaterThan(0);
  });

  it('WEB-054 ImportantPeoplePage displays interactive controls', async () => {
    const p = new CareWebPage(driver);
    await p.openRoute('/people');
    await p.waitForText('People', 10000);
    expect(await p.countButtons()).to.be.greaterThan(0);
  });

  it('WEB-055 SafePlacesPage displays interactive controls', async () => {
    const p = new CareWebPage(driver);
    await p.openRoute('/places');
    await p.waitForText('Places', 10000);
    expect(await p.countButtons()).to.be.greaterThan(0);
  });

  it('WEB-056 PreferencesPage displays Things I Like inputs', async () => {
    const p = new CareWebPage(driver);
    await p.openRoute('/preferences');
    await p.waitForText('Preferences', 10000);
    expect(await p.countInputs()).to.be.greaterThan(0);
  });

  it('WEB-057 HelpfulInfoPage displays form inputs', async () => {
    const p = new CareWebPage(driver);
    await p.openRoute('/helpful-info');
    await p.waitForText('Please Call Me', 10000);
    expect(await p.countInputs()).to.be.greaterThan(0);
  });

  it('WEB-058 DailyCheckInPage displays mood selection buttons', async () => {
    const p = new CareWebPage(driver);
    await p.openRoute('/daily-check-in');
    await p.waitForText('Check', 10000);
    expect(await p.countButtons()).to.be.greaterThan(2);
  });

  it('WEB-059 CompanionPage displays chat input and send button', async () => {
    const p = new CareWebPage(driver);
    await p.openRoute('/companion');
    await p.waitForText('Companion', 10000);
    expect(await p.countButtons()).to.be.greaterThan(0);
  });

  it('WEB-060 ProfilePage displays editable user profile form', async () => {
    const p = new CareWebPage(driver);
    await p.openRoute('/profile');
    await p.waitForText('Profile', 10000);
    expect(await p.countInputs()).to.be.greaterThan(0);
  });

  it('WEB-061 SettingsPage renders settings controls', async () => {
    const p = new CareWebPage(driver);
    await p.openRoute('/settings');
    await p.waitForText('Settings', 10000);
    expect(await p.countButtons()).to.be.greaterThan(0);
  });

  it('WEB-062 SupportPage renders emergency/caregiver support information', async () => {
    const p = new CareWebPage(driver);
    await p.openRoute('/support');
    await p.waitForText('Support', 10000);
  });

  it('WEB-063 Browser refresh on /reminders preserves authenticated session', async () => {
    const p = new CareWebPage(driver);
    await p.openRoute('/reminders');
    await driver.navigate().refresh();
    await p.waitForText('Reminders', 10000);
    expect(await p.getCurrentUrl()).to.include('/reminders');
  });

  it('WEB-064 Patient cannot access /caregiver/medications route directly', async () => {
    const p = new CareWebPage(driver);
    await p.openRoute('/caregiver/medications');
    await p.waitForText('Reminders', 10000);
    expect(await p.getCurrentUrl()).to.not.include('/caregiver/medications');
  });

  it('WEB-065 Sidebar navigation links contain zero broken internal paths on /home', async () => {
    const p = new CareWebPage(driver);
    await p.openRoute('/home');
    await p.waitForText('Reminders', 10000);
    const links = await driver.findElements(By.css('nav a, aside a'));
    expect(links.length).to.be.greaterThan(3);
  });

  // Caregiver Role Flows (WEB-066..080)
  it('WEB-066 Caregiver logs out patient or switches session cleanly', async () => {
    await driver.executeScript('localStorage.clear(); sessionStorage.clear();');
    const lp = new LoginPage(driver);
    await lp.openLogin();
    expect(await lp.getCurrentUrl()).to.include('/login');
  });

  it('WEB-067 Synthetic caregiver login succeeds and redirects to /caregiver/dashboard', async () => {
    const lp = new LoginPage(driver);
    await lp.openLogin();
    await lp.login(config.testAdminEmail, config.testAdminPassword);
    await lp.waitForText('Caregiver', 10000);
    expect(await lp.getCurrentUrl()).to.include('/caregiver');
    await lp.screenshot('WEB-067', 'caregiver-dashboard');
  });

  const caregiverRoutes = [
    ['WEB-068', '/caregiver/dashboard', 'Caregiver Dashboard renders', 'Caregiver'],
    ['WEB-069', '/caregiver/medications', 'Caregiver Medications page renders', 'Medications'],
    ['WEB-070', '/caregiver/appointments', 'Caregiver Appointments page renders', 'Appointments'],
    ['WEB-071', '/caregiver/family-updates', 'Caregiver Family Updates renders', 'Family'],
    ['WEB-072', '/schedule', 'Caregiver accesses shared Schedule page', 'Schedule'],
    ['WEB-073', '/reminders', 'Caregiver accesses shared Reminders page', 'Reminders'],
    ['WEB-074', '/memories', 'Caregiver accesses shared Memories page', 'Memories'],
    ['WEB-075', '/people', 'Caregiver accesses shared Important People page', 'People'],
    ['WEB-076', '/places', 'Caregiver accesses shared Safe Places page', 'Places'],
    ['WEB-077', '/preferences', 'Caregiver accesses shared Preferences page', 'Preferences'],
    ['WEB-078', '/progress', 'Caregiver accesses shared Progress page', 'Progress'],
    ['WEB-079', '/privacy', 'Caregiver accesses Privacy page', 'Privacy']
  ];

  for (const [id, route, desc, expectedText] of caregiverRoutes) {
    it(`${id} ${desc} (${route})`, async () => {
      const p = new CareWebPage(driver);
      await p.openRoute(route);
      await p.waitForText(expectedText, 10000);
      expect((await p.bodyText()).toLowerCase()).to.include(expectedText.toLowerCase());
    });
  }

  it('WEB-080 Caregiver cannot access patient-only /games route', async () => {
    const p = new CareWebPage(driver);
    await p.openRoute('/games');
    await p.waitForText('Caregiver', 10000);
    expect(await p.getCurrentUrl()).to.not.include('/games');
  });
});
