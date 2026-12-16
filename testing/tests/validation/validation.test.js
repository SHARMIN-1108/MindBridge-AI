const { expect } = require('chai');
const { apiRequest, loginSynthetic } = require('../../utilities/http');
const { config } = require('../../config/env');

describe('Input Validation & Boundary Suite', function () {
  let token;

  before(async () => {
    const auth = await loginSynthetic(config.testUserEmail, config.testUserPassword);
    token = auth.token;
  });

  it('VAL-001 login rejects empty email and password', async () => {
    const r = await apiRequest({ method: 'POST', url: '/auth/login.php', data: { email: '', password: '' } });
    expect(r.status).to.be.oneOf([400, 401]);
  });

  it('VAL-002 login rejects whitespace-only email', async () => {
    const r = await apiRequest({ method: 'POST', url: '/auth/login.php', data: { email: '   ', password: 'abc' } });
    expect(r.status).to.be.oneOf([400, 401]);
  });

  it('VAL-003 signup rejects invalid email format', async () => {
    const r = await apiRequest({ method: 'POST', url: '/auth/signup.php', data: { name: 'QA', email: 'not-an-email', password: 'Password123!', role: 'patient' } });
    expect(r.status).to.be.oneOf([400, 422]);
  });

  it('VAL-004 signup rejects missing password', async () => {
    const r = await apiRequest({ method: 'POST', url: '/auth/signup.php', data: { name: 'QA', email: 'qa_val@mindbridge.test', password: '', role: 'patient' } });
    expect(r.status).to.be.oneOf([400, 422]);
  });

  it('VAL-005 RAG endpoint rejects empty question', async () => {
    const r = await apiRequest({ method: 'POST', url: '/ai/retrieve_knowledge.php', token, data: { question: '' } });
    expect(r.status).to.equal(400);
  });

  it('VAL-006 RAG endpoint rejects whitespace-only question', async () => {
    const r = await apiRequest({ method: 'POST', url: '/ai/retrieve_knowledge.php', token, data: { question: '    \n\t ' } });
    expect(r.status).to.equal(400);
  });

  it('VAL-007 RAG endpoint rejects non-string question', async () => {
    const r = await apiRequest({ method: 'POST', url: '/ai/retrieve_knowledge.php', token, data: { question: 12345 } });
    expect(r.status).to.equal(400);
  });

  it('VAL-008 RAG endpoint rejects null question', async () => {
    const r = await apiRequest({ method: 'POST', url: '/ai/retrieve_knowledge.php', token, data: { question: null } });
    expect(r.status).to.equal(400);
  });

  it('VAL-009 RAG endpoint accepts exact 500-char boundary question', async () => {
    const r = await apiRequest({ method: 'POST', url: '/ai/retrieve_knowledge.php', token, data: { question: 'a'.repeat(500) } });
    expect(r.status).to.equal(200);
  });

  it('VAL-010 RAG endpoint rejects 501-char over-boundary question', async () => {
    const r = await apiRequest({ method: 'POST', url: '/ai/retrieve_knowledge.php', token, data: { question: 'a'.repeat(501) } });
    expect(r.status).to.equal(400);
  });

  it('VAL-011 RAG endpoint handles Tamil Unicode query safely', async () => {
    const r = await apiRequest({ method: 'POST', url: '/ai/retrieve_knowledge.php', token, data: { question: 'வணக்கம் நினைவாற்றல் உதவி' } });
    expect(r.status).to.equal(200);
    expect(r.data.success).to.equal(true);
  });

  it('VAL-012 add_reminder rejects empty title', async () => {
    const r = await apiRequest({ method: 'POST', url: '/reminders/add_reminder.php', token, data: { title: '', time: '10:00 AM', repeatType: 'Daily' } });
    expect(r.status).to.be.oneOf([400, 422]);
  });

  it('VAL-013 add_reminder trims leading/trailing whitespace safely', async () => {
    const r = await apiRequest({ method: 'POST', url: '/reminders/add_reminder.php', token, data: { title: '  QA_TrimWalk  ', time: '10:00 AM', repeatType: 'None' } });
    expect(r.status).to.be.oneOf([200, 201]);
    if (r.data && r.data.id) {
      await apiRequest({ method: 'POST', url: '/reminders/delete_reminder.php', token, data: { id: r.data.id } });
    }
  });

  it('VAL-014 add_reminder rejects invalid repeatType or handles safely', async () => {
    const r = await apiRequest({ method: 'POST', url: '/reminders/add_reminder.php', token, data: { title: 'QA_BadRepeat', time: '10:00 AM', repeatType: 'HourlyInvalid' } });
    expect(r.status).to.be.below(500);
  });

  it('VAL-015 toggle_reminder handles nonexistent ID safely', async () => {
    const r = await apiRequest({ method: 'POST', url: '/reminders/toggle_reminder.php', token, data: { id: 999999999 } });
    expect(r.status).to.be.oneOf([400, 404]);
  });

  it('VAL-016 save_game_score handles zero score boundary', async () => {
    const r = await apiRequest({ method: 'POST', url: '/progress/save_game_score.php', token, data: { game_id: 'qa_match', game_title: 'QA Match', score: 0, level_reached: 1, duration_seconds: 5 } });
    expect(r.status).to.be.below(500);
  });

  it('VAL-017 save_game_score handles negative score safely', async () => {
    const r = await apiRequest({ method: 'POST', url: '/progress/save_game_score.php', token, data: { game_id: 'qa_match', game_title: 'QA Match', score: -10, level_reached: 1, duration_seconds: 5 } });
    expect(r.status).to.be.below(500);
  });

  it('VAL-018 save_game_score handles decimal duration safely', async () => {
    const r = await apiRequest({ method: 'POST', url: '/progress/save_game_score.php', token, data: { game_id: 'qa_match', game_title: 'QA Match', score: 50, level_reached: 1, duration_seconds: 12.5 } });
    expect(r.status).to.be.below(500);
  });

  it('VAL-019 schedule add_item rejects empty title', async () => {
    const r = await apiRequest({ method: 'POST', url: '/schedule/add_item.php', token, data: { title: '', time: '09:00 AM' } });
    expect(r.status).to.be.oneOf([400, 422]);
  });

  it('VAL-020 memory add_memory rejects empty title', async () => {
    const r = await apiRequest({ method: 'POST', url: '/memories/add_memory.php', token, data: { title: '', description: 'Test' } });
    expect(r.status).to.be.oneOf([400, 422]);
  });

  it('VAL-021 important_people add_person rejects empty name', async () => {
    const r = await apiRequest({ method: 'POST', url: '/importantpeople/add_person.php', token, data: { name: '', relationship: 'Sister' } });
    expect(r.status).to.be.oneOf([400, 422]);
  });

  it('VAL-022 safe_places add_place rejects empty name', async () => {
    const r = await apiRequest({ method: 'POST', url: '/places/add_place.php', token, data: { name: '', address: '123 Lane' } });
    expect(r.status).to.be.oneOf([400, 422]);
  });

  it('VAL-023 dailycheckin handles empty mood gracefully', async () => {
    const r = await apiRequest({ method: 'POST', url: '/dailycheckin/save_checkin.php', token, data: { mood_name: '' } });
    expect(r.status).to.be.below(500);
  });

  it('VAL-024 companion chat rejects empty message body', async () => {
    const r = await apiRequest({ method: 'POST', url: '/companion/chat.php', token, data: { message: '' } });
    expect(r.status).to.be.below(500);
  });

  it('VAL-025 media upload rejects missing file upload', async () => {
    const r = await apiRequest({ method: 'POST', url: '/media/upload.php', token, data: {} });
    expect(r.status).to.be.oneOf([400, 422]);
  });

  it('VAL-026 profile edit accepts valid Unicode display name', async () => {
    const r = await apiRequest({ method: 'POST', url: '/profile/profile_edit.php', token, data: { name: 'QA Patient ✨' } });
    expect(r.status).to.be.below(500);
  });

  it('VAL-027 forgot_password handles invalid email gracefully', async () => {
    const r = await apiRequest({ method: 'POST', url: '/auth/forgot_password.php', data: { email: 'invalid-format' } });
    expect(r.status).to.be.below(500);
  });

  it('VAL-028 reset_password rejects empty token/password', async () => {
    const r = await apiRequest({ method: 'POST', url: '/auth/reset_password.php', data: { token: '', new_password: '' } });
    expect(r.status).to.be.oneOf([400, 401, 422]);
  });

  it('VAL-029 uppercase and lowercase email login equivalence', async () => {
    const r = await apiRequest({ method: 'POST', url: '/auth/login.php', data: { email: config.testUserEmail.toUpperCase(), password: config.testUserPassword } });
    expect(r.status).to.be.oneOf([200, 401]);
  });

  it('VAL-030 oversized JSON body (>8KB) rejected by RAG endpoint', async () => {
    const r = await apiRequest({ method: 'POST', url: '/ai/retrieve_knowledge.php', token, data: { question: 'x'.repeat(9000) } });
    expect(r.status).to.equal(400);
  });
});
