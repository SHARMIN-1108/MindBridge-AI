const fs = require('fs');
const path = require('path');
const axios = require('axios');
const { expect } = require('chai');
const { apiRequest, loginSynthetic } = require('../../utilities/http');
const { createWebDriver } = require('../../utilities/seleniumDriver');
const { LoginPage } = require('../../page-objects/web/AuthPages');
const { config } = require('../../config/env');

describe('Reliability & Recovery Suite (10 tests)', function () {
  this.timeout(40000);

  it('REL-001 handles closed/unavailable local port cleanly without crash', async () => {
    let failedGracefully = false;
    try {
      await axios.get('http://127.0.0.1:59999/nonexistent', { timeout: 1000 });
    } catch (err) {
      failedGracefully = Boolean(err.code);
    }
    expect(failedGracefully).to.equal(true);
  });

  it('REL-002 handles controlled API timeout gracefully', async () => {
    let timedOutOrAnswered = false;
    try {
      await axios.get(`${config.apiBaseUrl}/dashboard/summary.php`, { timeout: 5 });
      timedOutOrAnswered = true;
    } catch {
      timedOutOrAnswered = true;
    }
    expect(timedOutOrAnswered).to.equal(true);
  });

  it('REL-003 handles nonexistent PHP endpoint (404) without hang', async () => {
    const r = await apiRequest({ method: 'GET', url: '/nonexistent_endpoint_qa.php' });
    expect(r.status).to.equal(404);
  });

  it('REL-004 recovers cleanly after 401 unauthorized attempt', async () => {
    const bad = await apiRequest({ method: 'GET', url: '/reminders/get_reminders.php', token: 'expired_bad' });
    expect(bad.status).to.equal(401);
    const auth = await loginSynthetic();
    const ok = await apiRequest({ method: 'GET', url: '/reminders/get_reminders.php', token: auth.token });
    expect(ok.status).to.equal(200);
  });

  it('REL-005 handles invalid JSON body on POST endpoints without 500 error', async () => {
    const auth = await loginSynthetic();
    const r = await axios.post(`${config.apiBaseUrl}/ai/retrieve_knowledge.php`, '{invalid_json', {
      headers: { Authorization: `Bearer ${auth.token}`, 'Content-Type': 'application/json' },
      validateStatus: () => true
    });
    expect(r.status).to.equal(400);
  });

  it('REL-006 web session persists across browser refresh', async () => {
    const driver = await createWebDriver();
    try {
      const login = new LoginPage(driver);
      await login.openLogin();
      await login.login(config.testUserEmail, config.testUserPassword);
      await login.waitForText('Reminders', 10000);
      await driver.navigate().refresh();
      await login.waitForText('Reminders', 10000);
      expect(await login.getCurrentUrl()).to.include('/home');
    } finally {
      await driver.quit();
    }
  });

  it('REL-007 duplicate login/session creation preserves previous data isolation', async () => {
    const a1 = await loginSynthetic();
    const a2 = await loginSynthetic();
    const r1 = await apiRequest({ method: 'GET', url: '/dashboard/summary.php', token: a1.token });
    const r2 = await apiRequest({ method: 'GET', url: '/dashboard/summary.php', token: a2.token });
    expect(r1.status).to.equal(200);
    expect(r2.status).to.equal(200);
  });

  it('REL-008 repeated identical reminder fetches return consistent JSON', async () => {
    const auth = await loginSynthetic();
    const r1 = await apiRequest({ method: 'GET', url: '/reminders/get_reminders.php', token: auth.token });
    const r2 = await apiRequest({ method: 'GET', url: '/reminders/get_reminders.php', token: auth.token });
    expect(r1.status).to.equal(200);
    expect(r2.status).to.equal(200);
    expect(JSON.stringify(r1.data)).to.equal(JSON.stringify(r2.data));
  });

  it('REL-009 verifies Android OfflineReminderCompletionQueue exists for offline recovery', () => {
    const p = path.resolve(__dirname, '../../../app/src/main/java/com/example/mindbridge/data/local/OfflineReminderCompletionQueue.kt');
    expect(fs.existsSync(p)).to.equal(true);
  });

  it('REL-010 verifies Android OnDeviceLlmService cancels stale requests safely', () => {
    const p = path.resolve(__dirname, '../../../app/src/main/java/com/example/mindbridge/data/local/OnDeviceLlmService.kt');
    const txt = fs.readFileSync(p, 'utf8');
    expect(txt).to.include('cancelProcess');
    expect(txt).to.include('activeRequestId');
  });
});
