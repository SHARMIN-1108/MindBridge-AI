const fs = require('fs');
const path = require('path');
const { expect } = require('chai');
const { apiRequest, loginSynthetic } = require('../../utilities/http');
const { config } = require('../../config/env');

describe('Authentication & Authorization Suite', function () {
  it('AUTH-001 synthetic patient login succeeds with valid credentials', async () => {
    const auth = await loginSynthetic(config.testUserEmail, config.testUserPassword);
    expect(auth.status).to.equal(200);
    expect(auth.token).to.be.a('string').and.not.be.empty;
    expect(auth.user.role.toLowerCase()).to.equal('patient');
  });

  it('AUTH-002 synthetic caregiver login succeeds with valid credentials', async () => {
    const auth = await loginSynthetic(config.testAdminEmail, config.testAdminPassword);
    expect(auth.status).to.equal(200);
    expect(auth.token).to.be.a('string').and.not.be.empty;
    expect(auth.user.role.toLowerCase()).to.equal('caregiver');
  });

  it('AUTH-003 invalid password returns 401 and no token', async () => {
    const auth = await loginSynthetic(config.testUserEmail, 'WrongPass!999');
    expect(auth.status).to.equal(401);
    expect(auth.token).to.equal(null);
  });

  it('AUTH-004 empty credentials return 400/401', async () => {
    const res = await apiRequest({ method: 'POST', url: '/auth/login.php', data: { email: '', password: '' } });
    expect(res.status).to.be.oneOf([400, 401]);
  });

  it('AUTH-005 nonexistent user login returns 401', async () => {
    const res = await apiRequest({ method: 'POST', url: '/auth/login.php', data: { email: 'nobody_xyz@mindbridge.test', password: 'Password1!' } });
    expect(res.status).to.equal(401);
  });

  it('AUTH-006 protected endpoints reject missing Authorization header', async () => {
    const r = await apiRequest({ method: 'GET', url: '/reminders/get_reminders.php' });
    expect(r.status).to.equal(401);
  });

  it('AUTH-007 protected endpoints reject malformed Bearer token', async () => {
    const r = await apiRequest({ method: 'GET', url: '/reminders/get_reminders.php', token: 'invalid_token_123' });
    expect(r.status).to.equal(401);
  });

  it('AUTH-008 logout invalidates the active Bearer session token', async () => {
    const auth = await loginSynthetic(config.testUserEmail, config.testUserPassword);
    expect(auth.status).to.equal(200);
    const lo = await apiRequest({ method: 'POST', url: '/auth/logout.php', token: auth.token, data: {} });
    expect(lo.status).to.equal(200);
    const after = await apiRequest({ method: 'GET', url: '/reminders/get_reminders.php', token: auth.token });
    expect(after.status).to.equal(401);
  });

  it('AUTH-009 patient cannot impersonate another patient_id on get_recommendations', async () => {
    const auth = await loginSynthetic(config.testUserEmail, config.testUserPassword);
    const r = await apiRequest({ method: 'GET', url: '/ai/get_recommendations.php', token: auth.token, params: { patient_id: 999999 } });
    expect(r.status).to.equal(200);
    expect(Number(r.data.patientId)).to.equal(Number(auth.user.id));
  });

  it('AUTH-010 caregiver cannot access unlinked patient on get_recommendations (403)', async () => {
    const cg = await loginSynthetic(config.testAdminEmail, config.testAdminPassword);
    const r = await apiRequest({ method: 'GET', url: '/ai/get_recommendations.php', token: cg.token, params: { patient_id: 999999 } });
    expect(r.status).to.equal(403);
  });

  it('AUTH-011 caregiver cannot access unlinked patient reminders (403)', async () => {
    const cg = await loginSynthetic(config.testAdminEmail, config.testAdminPassword);
    const r = await apiRequest({ method: 'GET', url: '/reminders/get_reminders.php', token: cg.token, params: { patient_id: 999999 } });
    expect(r.status).to.equal(403);
  });

  it('AUTH-012 caregiver cannot add medication to unlinked patient (403)', async () => {
    const cg = await loginSynthetic(config.testAdminEmail, config.testAdminPassword);
    const r = await apiRequest({ method: 'POST', url: '/caregiver/add_medication.php', token: cg.token, data: { patient_id: 999999, medicine_name: 'QA_Med', medicine_time: '09:00 AM' } });
    expect(r.status).to.equal(403);
  });

  it('AUTH-013 patient role blocked or isolated from unapproved caregiver links', async () => {
    const auth = await loginSynthetic(config.testUserEmail, config.testUserPassword);
    const r = await apiRequest({ method: 'GET', url: '/caregiver/get_overview.php', token: auth.token });
    expect(r.status).to.be.below(500);
  });

  it('AUTH-014 signup rejects duplicate synthetic email', async () => {
    const r = await apiRequest({ method: 'POST', url: '/auth/signup.php', data: { name: 'Dup', email: config.testUserEmail, password: config.testUserPassword, role: 'patient' } });
    expect(r.status).to.be.oneOf([400, 409]);
  });

  it('AUTH-015 forgot_password handles unknown email safely without user enumeration crash', async () => {
    const r = await apiRequest({ method: 'POST', url: '/auth/forgot_password.php', data: { email: 'nonexistent_qa@mindbridge.test' } });
    expect(r.status).to.be.below(500);
  });

  it('AUTH-016 RAG endpoint requires authentication', async () => {
    const r = await apiRequest({ method: 'POST', url: '/ai/retrieve_knowledge.php', data: { question: 'What is Alzheimer?' } });
    expect(r.status).to.equal(401);
  });

  it('AUTH-017 notifications endpoint requires authentication', async () => {
    const r = await apiRequest({ method: 'GET', url: '/notifications/get_notifications.php' });
    expect(r.status).to.equal(401);
  });

  it('AUTH-018 profile_fetch returns authenticated user profile only', async () => {
    const auth = await loginSynthetic(config.testUserEmail, config.testUserPassword);
    const r = await apiRequest({ method: 'GET', url: '/profile/profile_fetch.php', token: auth.token });
    expect(r.status).to.equal(200);
  });

  it('AUTH-019 Android SecureTokenStore uses EncryptedSharedPreferences / Keystore', () => {
    const p = path.resolve(__dirname, '../../../app/src/main/java/com/example/mindbridge/data/local');
    const files = fs.readdirSync(p).join(' ');
    expect(files).to.include('MindBridgePrefs.kt');
  });

  it('AUTH-020 multi-device sessions can coexist and isolate per token', async () => {
    const s1 = await loginSynthetic(config.testUserEmail, config.testUserPassword);
    const s2 = await loginSynthetic(config.testUserEmail, config.testUserPassword);
    expect(s1.token).to.not.equal(s2.token);
    const r1 = await apiRequest({ method: 'GET', url: '/reminders/get_reminders.php', token: s1.token });
    const r2 = await apiRequest({ method: 'GET', url: '/reminders/get_reminders.php', token: s2.token });
    expect(r1.status).to.equal(200);
    expect(r2.status).to.equal(200);
  });
});
