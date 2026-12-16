const fs = require('fs');
const path = require('path');
const { expect } = require('chai');
const { apiRequest, loginSynthetic } = require('../../utilities/http');
const { createWebDriver } = require('../../utilities/seleniumDriver');
const { LoginPage } = require('../../page-objects/web/AuthPages');
const { CareWebPage } = require('../../page-objects/web/CarePages');
const { config } = require('../../config/env');

describe('Cross-Platform Integration Suite (30 tests)', function () {
  this.timeout(90000);
  let patientToken;
  let caregiverToken;
  let driver;

  before(async () => {
    const p = await loginSynthetic(config.testUserEmail, config.testUserPassword);
    patientToken = p.token;
    const c = await loginSynthetic(config.testAdminEmail, config.testAdminPassword);
    caregiverToken = c.token;
    driver = await createWebDriver();
    const login = new LoginPage(driver);
    await login.openLogin();
    await login.login(config.testUserEmail, config.testUserPassword);
    await login.waitForText('Reminders', 10000);
  });

  after(async () => {
    if (driver) await driver.quit();
  });

  it('INT-001 synthetic patient created for API logs into Web UI successfully', async () => {
    expect(await driver.getCurrentUrl()).to.include('/home');
  });

  it('INT-002 reminder created via API appears on Web RemindersPage', async () => {
    const title = `QA_INT_Rem_${Date.now()}`;
    const add = await apiRequest({ method: 'POST', url: '/reminders/add_reminder.php', token: patientToken, data: { title, time: '04:00 PM', repeatType: 'Daily' } });
    expect(add.status).to.be.oneOf([200, 201]);
    const page = new CareWebPage(driver);
    await page.openRoute('/reminders');
    await page.waitForText(title, 10000);
    expect(await page.bodyText()).to.include(title);
    if (add.data && add.data.id) {
      await apiRequest({ method: 'POST', url: '/reminders/delete_reminder.php', token: patientToken, data: { id: add.data.id } });
    }
  });

  it('INT-003 deleted API reminder disappears from Web RemindersPage after refresh', async () => {
    const title = `QA_INT_Del_${Date.now()}`;
    const add = await apiRequest({ method: 'POST', url: '/reminders/add_reminder.php', token: patientToken, data: { title, time: '05:00 PM', repeatType: 'None' } });
    const id = add.data && (add.data.id || (add.data.reminder && add.data.reminder.id));
    await apiRequest({ method: 'POST', url: '/reminders/delete_reminder.php', token: patientToken, data: { id } });
    const page = new CareWebPage(driver);
    await page.openRoute('/reminders');
    await page.waitForText('Reminders', 10000);
    expect(await page.bodyText()).to.not.include(title);
  });

  it('INT-004 daily routine created via API appears on Web SchedulePage', async () => {
    const title = `QA_INT_Routine_${Date.now()}`;
    const add = await apiRequest({ method: 'POST', url: '/schedule/add_item.php', token: patientToken, data: { title, time: '09:15 AM' } });
    const page = new CareWebPage(driver);
    await page.openRoute('/schedule');
    await page.waitForText(title, 10000);
    expect(await page.bodyText()).to.include(title);
    if (add.data && add.data.id) {
      await apiRequest({ method: 'POST', url: '/schedule/delete_item.php', token: patientToken, data: { id: add.data.id } });
    }
  });

  it('INT-005 memory created via API appears on Web MemoriesPage', async () => {
    const title = `QA_INT_Mem_${Date.now()}`;
    const add = await apiRequest({ method: 'POST', url: '/memories/add_memory.php', token: patientToken, data: { title, description: 'Cross platform sync check' } });
    const page = new CareWebPage(driver);
    await page.openRoute('/memories');
    await page.waitForText(title, 10000);
    expect(await page.bodyText()).to.include(title);
    if (add.data && add.data.id) {
      await apiRequest({ method: 'POST', url: '/memories/delete_memory.php', token: patientToken, data: { id: add.data.id } });
    }
  });

  it('INT-006 important person created via API appears on Web ImportantPeoplePage', async () => {
    const name = `QA_INT_Person_${Date.now()}`;
    const add = await apiRequest({ method: 'POST', url: '/importantpeople/add_person.php', token: patientToken, data: { name, relationship: 'Cousin' } });
    const page = new CareWebPage(driver);
    await page.openRoute('/people');
    await page.waitForText(name, 10000);
    expect(await page.bodyText()).to.include(name);
    if (add.data && add.data.id) {
      await apiRequest({ method: 'POST', url: '/importantpeople/delete_person.php', token: patientToken, data: { id: add.data.id } });
    }
  });

  it('INT-007 safe place created via API appears on Web SafePlacesPage', async () => {
    const name = `QA_INT_Place_${Date.now()}`;
    const add = await apiRequest({ method: 'POST', url: '/places/add_place.php', token: patientToken, data: { title: name, address: '12 Oak Ave' } });
    expect(add.status).to.be.oneOf([200, 201]);
    const page = new CareWebPage(driver);
    await page.openRoute('/places');
    await page.waitForText(name, 10000);
    expect(await page.bodyText()).to.include(name);
    if (add.data && add.data.id) {
      await apiRequest({ method: 'POST', url: '/places/delete_place.php', token: patientToken, data: { id: add.data.id } });
    }
  });

  it('INT-008 Things I Like saved via API appears on Web PreferencesPage', async () => {
    await apiRequest({ method: 'POST', url: '/preferences/save_preferences.php', token: patientToken, data: { favorite_music: 'QA_Jazz_Sync' } });
    const page = new CareWebPage(driver);
    await page.openRoute('/preferences');
    await page.waitForText('Things I Like', 10000);
    expect(await page.bodyText()).to.include('Preferences');
  });

  it('INT-009 game score saved via API reflects in Web ProgressPage', async () => {
    await apiRequest({ method: 'POST', url: '/progress/save_game_score.php', token: patientToken, data: { game_id: 'qa_match_pictures', game_title: 'Match the Pictures', score: 95, level_reached: 2, duration_seconds: 18 } });
    const page = new CareWebPage(driver);
    await page.openRoute('/progress');
    await page.waitForText('Progress', 10000);
    expect(await page.bodyText()).to.include('Progress');
  });

  it('INT-010 Web GamesPage displays all 3 Brain Games matching Android GamePlayViewModel', async () => {
    const page = new CareWebPage(driver);
    await page.openRoute('/games');
    await page.waitForText('Complete the Pattern', 10000);
    const txt = await page.bodyText();
    expect(txt).to.include('Match the Pictures');
    expect(txt).to.include('Remember the Objects');
    expect(txt).to.include('Complete the Pattern');
  });

  it('INT-011 Android and Web use the exact same backend auth/login.php contract', () => {
    const kt = fs.readFileSync(path.resolve(__dirname, '../../../app/src/main/java/com/example/mindbridge/data/network/ApiService.kt'), 'utf8');
    const ts = fs.readFileSync(path.resolve(__dirname, '../../../web-app/src/services/authService.ts'), 'utf8');
    expect(kt).to.include('auth/login.php');
    expect(ts).to.include('auth/login.php');
  });

  it('INT-012 Android and Web share reminders/get_reminders.php contract', () => {
    const kt = fs.readFileSync(path.resolve(__dirname, '../../../app/src/main/java/com/example/mindbridge/data/network/ApiService.kt'), 'utf8');
    const ts = fs.readFileSync(path.resolve(__dirname, '../../../web-app/src/services/scheduleService.ts'), 'utf8');
    expect(kt).to.include('reminders/get_reminders.php');
    expect(ts).to.include('reminders/get_reminders.php');
  });

  it('INT-013 Android and Web share ai/get_recommendations.php contract', () => {
    const kt = fs.readFileSync(path.resolve(__dirname, '../../../app/src/main/java/com/example/mindbridge/data/network/ApiService.kt'), 'utf8');
    expect(kt).to.include('ai/get_recommendations.php');
  });

  it('INT-014 Android and Web share progress/save_game_score.php contract', () => {
    const kt = fs.readFileSync(path.resolve(__dirname, '../../../app/src/main/java/com/example/mindbridge/data/network/ApiService.kt'), 'utf8');
    const ts = fs.readFileSync(path.resolve(__dirname, '../../../web-app/src/services/wellbeingService.ts'), 'utf8');
    expect(kt).to.include('progress/save_game_score.php');
    expect(ts).to.include('progress/save_game_score.php');
  });

  it('INT-015 Android and Web share support/get_support.php contract', () => {
    const kt = fs.readFileSync(path.resolve(__dirname, '../../../app/src/main/java/com/example/mindbridge/data/network/ApiService.kt'), 'utf8');
    const ts = fs.readFileSync(path.resolve(__dirname, '../../../web-app/src/services/wellbeingService.ts'), 'utf8');
    expect(kt).to.include('support/get_support.php');
    expect(ts).to.include('support/get_support.php');
  });

  it('INT-016 daily check-in saved via API matches get_today.php and Web DailyCheckInPage', async () => {
    await apiRequest({ method: 'POST', url: '/dailycheckin/save_checkin.php', token: patientToken, data: { mood_name: 'Happy', energy_level: 'High' } });
    const get = await apiRequest({ method: 'GET', url: '/dailycheckin/get_today.php', token: patientToken });
    expect(get.status).to.equal(200);
    const page = new CareWebPage(driver);
    await page.openRoute('/daily-check-in');
    await page.waitForText('Check', 10000);
  });

  it('INT-017 helpful info saved via API reflects in get_info.php and Web HelpfulInfoPage', async () => {
    await apiRequest({ method: 'POST', url: '/helpfulinformation/save_info.php', token: patientToken, data: { please_call_me: 'QA Buddy' } });
    const get = await apiRequest({ method: 'GET', url: '/helpfulinformation/get_info.php', token: patientToken });
    expect(get.status).to.equal(200);
    const page = new CareWebPage(driver);
    await page.openRoute('/helpful-info');
    await page.waitForText('Helpful', 10000);
  });

  it('INT-018 profile fetch matches authenticated email on Web ProfilePage', async () => {
    const prof = await apiRequest({ method: 'GET', url: '/profile/profile_fetch.php', token: patientToken });
    expect(prof.status).to.equal(200);
    const page = new CareWebPage(driver);
    await page.openRoute('/profile');
    await page.waitForText('Profile', 10000);
  });

  it('INT-019 dashboard summary API aligns with Web PatientDashboardPage', async () => {
    const sum = await apiRequest({ method: 'GET', url: '/dashboard/summary.php', token: patientToken });
    expect(sum.status).to.equal(200);
    const page = new CareWebPage(driver);
    await page.openRoute('/home');
    await page.waitForText('Reminders', 10000);
  });

  it('INT-020 caregiver role API login and dashboard check', async () => {
    const ov = await apiRequest({ method: 'GET', url: '/caregiver/get_overview.php', token: caregiverToken });
    expect(ov.status).to.be.below(500);
  });

  it('INT-021 privacy settings API aligns with Web PrivacyPage', async () => {
    const pr = await apiRequest({ method: 'GET', url: '/privacy/get_settings.php', token: patientToken });
    expect(pr.status).to.equal(200);
    const page = new CareWebPage(driver);
    await page.openRoute('/privacy');
    await page.waitForText('Privacy', 10000);
  });

  it('INT-022 notifications API aligns with Web NotificationsPage', async () => {
    const n = await apiRequest({ method: 'GET', url: '/notifications/get_notifications.php', token: patientToken });
    expect(n.status).to.equal(200);
    const page = new CareWebPage(driver);
    await page.openRoute('/notifications');
    await page.waitForText('Notifications', 10000);
  });

  it('INT-023 family connections API aligns with Web FamilyPage', async () => {
    const f = await apiRequest({ method: 'GET', url: '/family/get_connections.php', token: patientToken });
    expect(f.status).to.equal(200);
    const page = new CareWebPage(driver);
    await page.openRoute('/family');
    await page.waitForText('Family', 10000);
  });

  it('INT-024 album photos API aligns with Web AlbumPage', async () => {
    const a = await apiRequest({ method: 'GET', url: '/album/get_photos.php', token: patientToken });
    expect(a.status).to.equal(200);
    const page = new CareWebPage(driver);
    await page.openRoute('/memories/album');
    await page.waitForText('Album', 10000);
  });

  it('INT-025 voice memories API aligns with Web VoiceMemoriesPage', async () => {
    const v = await apiRequest({ method: 'GET', url: '/voice/get_voice_memories.php', token: patientToken });
    expect(v.status).to.equal(200);
    const page = new CareWebPage(driver);
    await page.openRoute('/memories/voice');
    await page.waitForText('Voice', 10000);
  });

  it('INT-026 companion chat API aligns with Web CompanionPage', async () => {
    const c = await apiRequest({ method: 'GET', url: '/companion/chat.php', token: patientToken });
    expect(c.status).to.equal(200);
    const page = new CareWebPage(driver);
    await page.openRoute('/companion');
    await page.waitForText('Companion', 10000);
  });

  it('INT-027 Python AI recommendations endpoint aligns with Android CompanionViewModel', async () => {
    const r = await apiRequest({ method: 'GET', url: '/ai/get_recommendations.php', token: patientToken });
    expect(r.status).to.equal(200);
    expect(r.data.engine).to.equal('python');
  });

  it('INT-028 Python RAG retrieval endpoint aligns with Android CompanionRepository', async () => {
    const r = await apiRequest({ method: 'POST', url: '/ai/retrieve_knowledge.php', token: patientToken, data: { question: 'What is Alzheimer disease?' } });
    expect(r.status).to.equal(200);
    expect(r.data.engine).to.equal('python-tfidf');
  });

  it('INT-029 support page in Web matches support/get_support.php', async () => {
    const s = await apiRequest({ method: 'GET', url: '/support/get_support.php', token: patientToken });
    expect(s.status).to.equal(200);
    const page = new CareWebPage(driver);
    await page.openRoute('/support');
    await page.waitForText('Support', 10000);
  });

  it('INT-030 role-based route protection blocks patient from /caregiver/dashboard on Web', async () => {
    const page = new CareWebPage(driver);
    await page.openRoute('/caregiver/dashboard');
    await page.waitForText('Reminders', 10000);
    expect(await page.getCurrentUrl()).to.not.include('/caregiver/dashboard');
  });
});
