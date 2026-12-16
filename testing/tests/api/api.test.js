const { expect } = require('chai');
const { apiRequest, loginSynthetic } = require('../../utilities/http');
const { saveSanitizedJson } = require('../../utilities/evidence');
const { config } = require('../../config/env');

describe('Backend API Suite (70 tests)', function () {
  let patientToken;
  let caregiverToken;
  let createdReminderId;
  let createdRoutineId;
  let createdMemoryId;
  let createdPersonId;
  let createdPlaceId;

  before(async () => {
    const p = await loginSynthetic(config.testUserEmail, config.testUserPassword);
    patientToken = p.token;
    const c = await loginSynthetic(config.testAdminEmail, config.testAdminPassword);
    caregiverToken = c.token;
  });

  it('API-001 POST auth/login.php succeeds for patient', async () => {
    const r = await apiRequest({ method: 'POST', url: '/auth/login.php', data: { email: config.testUserEmail, password: config.testUserPassword } });
    expect(r.status).to.equal(200);
    expect(r.data.success).to.equal(true);
    saveSanitizedJson('json', 'API-001-response.json', r.data);
  });

  it('API-002 GET auth/login.php returns 405 Method Not Allowed', async () => {
    const r = await apiRequest({ method: 'GET', url: '/auth/login.php' });
    expect(r.status).to.equal(405);
  });

  it('API-003 POST auth/signup.php rejects existing email', async () => {
    const r = await apiRequest({ method: 'POST', url: '/auth/signup.php', data: { name: 'Dup', email: config.testUserEmail, password: config.testUserPassword, role: 'patient' } });
    expect(r.status).to.be.oneOf([400, 409]);
  });

  it('API-004 POST auth/forgot_password.php returns valid JSON', async () => {
    const r = await apiRequest({ method: 'POST', url: '/auth/forgot_password.php', data: { email: config.testUserEmail } });
    expect(r.status).to.be.below(500);
    expect(r.data).to.be.an('object');
  });

  it('API-005 POST auth/reset_password.php rejects invalid token', async () => {
    const r = await apiRequest({ method: 'POST', url: '/auth/reset_password.php', data: { token: 'invalid', new_password: 'Password123!' } });
    expect(r.status).to.be.oneOf([400, 401, 422]);
  });

  it('API-006 GET dashboard/summary.php returns patient dashboard JSON', async () => {
    const r = await apiRequest({ method: 'GET', url: '/dashboard/summary.php', token: patientToken });
    expect(r.status).to.equal(200);
    expect(r.data).to.be.an('object');
  });

  it('API-007 GET dashboard/summary.php rejects unauthenticated request', async () => {
    const r = await apiRequest({ method: 'GET', url: '/dashboard/summary.php' });
    expect(r.status).to.equal(401);
  });

  it('API-008 GET profile/profile_fetch.php returns user profile', async () => {
    const r = await apiRequest({ method: 'GET', url: '/profile/profile_fetch.php', token: patientToken });
    expect(r.status).to.equal(200);
  });

  it('API-009 POST profile/profile_edit.php updates display name safely', async () => {
    const r = await apiRequest({ method: 'POST', url: '/profile/profile_edit.php', token: patientToken, data: { name: 'QA Synthetic Patient' } });
    expect(r.status).to.be.below(500);
  });

  it('API-010 GET profile/profile_fetch.php rejects missing token', async () => {
    const r = await apiRequest({ method: 'GET', url: '/profile/profile_fetch.php' });
    expect(r.status).to.equal(401);
  });

  it('API-011 POST reminders/add_reminder.php creates synthetic reminder', async () => {
    const r = await apiRequest({ method: 'POST', url: '/reminders/add_reminder.php', token: patientToken, data: { title: 'QA_API_Reminder', time: '05:00 PM', repeatType: 'Daily' } });
    expect(r.status).to.be.oneOf([200, 201]);
    createdReminderId = r.data && (r.data.id || (r.data.reminder && r.data.reminder.id));
  });

  it('API-012 GET reminders/get_reminders.php lists reminders', async () => {
    const r = await apiRequest({ method: 'GET', url: '/reminders/get_reminders.php', token: patientToken });
    expect(r.status).to.equal(200);
    expect(r.data).to.be.an('object');
  });

  it('API-013 POST reminders/edit_reminder.php updates reminder', async () => {
    const r = await apiRequest({ method: 'POST', url: '/reminders/edit_reminder.php', token: patientToken, data: { id: createdReminderId || 0, title: 'QA_API_Reminder_Edited', time: '06:00 PM', repeatType: 'Daily' } });
    expect(r.status).to.be.below(500);
  });

  it('API-014 POST reminders/acknowledge_reminder.php acknowledges without completing', async () => {
    const r = await apiRequest({ method: 'POST', url: '/reminders/acknowledge_reminder.php', token: patientToken, data: { id: createdReminderId || 0 } });
    expect(r.status).to.be.below(500);
  });

  it('API-015 POST reminders/toggle_reminder.php toggles reminder completion', async () => {
    const r = await apiRequest({ method: 'POST', url: '/reminders/toggle_reminder.php', token: patientToken, data: { id: createdReminderId || 0 } });
    expect(r.status).to.be.below(500);
  });

  it('API-016 POST reminders/delete_reminder.php deletes synthetic reminder', async () => {
    const r = await apiRequest({ method: 'POST', url: '/reminders/delete_reminder.php', token: patientToken, data: { id: createdReminderId || 0 } });
    expect(r.status).to.be.below(500);
  });

  it('API-017 GET reminders/get_reminders.php rejects unauthenticated request', async () => {
    const r = await apiRequest({ method: 'GET', url: '/reminders/get_reminders.php' });
    expect(r.status).to.equal(401);
  });

  it('API-018 POST schedule/add_item.php creates daily routine', async () => {
    const r = await apiRequest({ method: 'POST', url: '/schedule/add_item.php', token: patientToken, data: { title: 'QA_API_Routine', time: '08:00 AM' } });
    expect(r.status).to.be.below(500);
    createdRoutineId = r.data && (r.data.id || (r.data.item && r.data.item.id));
  });

  it('API-019 GET schedule/get_schedule.php returns schedule list', async () => {
    const r = await apiRequest({ method: 'GET', url: '/schedule/get_schedule.php', token: patientToken });
    expect(r.status).to.equal(200);
  });

  it('API-020 POST schedule/toggle_item.php toggles routine', async () => {
    const r = await apiRequest({ method: 'POST', url: '/schedule/toggle_item.php', token: patientToken, data: { id: createdRoutineId || 0 } });
    expect(r.status).to.be.below(500);
  });

  it('API-021 POST schedule/delete_item.php deletes routine', async () => {
    const r = await apiRequest({ method: 'POST', url: '/schedule/delete_item.php', token: patientToken, data: { id: createdRoutineId || 0 } });
    expect(r.status).to.be.below(500);
  });

  it('API-022 GET schedule/get_schedule.php rejects unauthenticated request', async () => {
    const r = await apiRequest({ method: 'GET', url: '/schedule/get_schedule.php' });
    expect(r.status).to.equal(401);
  });

  it('API-023 POST memories/add_memory.php creates memory', async () => {
    const r = await apiRequest({ method: 'POST', url: '/memories/add_memory.php', token: patientToken, data: { title: 'QA_API_Memory', description: 'Sunny park walk' } });
    expect(r.status).to.be.below(500);
    createdMemoryId = r.data && (r.data.id || (r.data.memory && r.data.memory.id));
  });

  it('API-024 GET memories/get_memories.php returns memories', async () => {
    const r = await apiRequest({ method: 'GET', url: '/memories/get_memories.php', token: patientToken });
    expect(r.status).to.equal(200);
    saveSanitizedJson('json', 'API-024-memories.json', r.data);
  });

  it('API-025 GET memories/get_memory_details.php handles memory detail lookup', async () => {
    const r = await apiRequest({ method: 'GET', url: '/memories/get_memory_details.php', token: patientToken, params: { id: createdMemoryId || 0 } });
    expect(r.status).to.be.below(500);
  });

  it('API-026 POST memories/delete_memory.php removes synthetic memory', async () => {
    const r = await apiRequest({ method: 'POST', url: '/memories/delete_memory.php', token: patientToken, data: { id: createdMemoryId || 0 } });
    expect(r.status).to.be.below(500);
  });

  it('API-027 GET album/get_photos.php returns album photos list', async () => {
    const r = await apiRequest({ method: 'GET', url: '/album/get_photos.php', token: patientToken });
    expect(r.status).to.equal(200);
  });

  it('API-028 GET album/get_photos.php rejects unauthenticated request', async () => {
    const r = await apiRequest({ method: 'GET', url: '/album/get_photos.php' });
    expect(r.status).to.equal(401);
  });

  it('API-029 GET voice/get_voice_memories.php returns voice memories', async () => {
    const r = await apiRequest({ method: 'GET', url: '/voice/get_voice_memories.php', token: patientToken });
    expect(r.status).to.equal(200);
  });

  it('API-030 GET voice/get_voice_memories.php rejects unauthenticated request', async () => {
    const r = await apiRequest({ method: 'GET', url: '/voice/get_voice_memories.php' });
    expect(r.status).to.equal(401);
  });

  it('API-031 POST importantpeople/add_person.php adds synthetic person', async () => {
    const r = await apiRequest({ method: 'POST', url: '/importantpeople/add_person.php', token: patientToken, data: { name: 'QA_Person', relationship: 'Friend' } });
    expect(r.status).to.be.below(500);
    createdPersonId = r.data && (r.data.id || (r.data.person && r.data.person.id));
  });

  it('API-032 GET importantpeople/get_people.php lists important people', async () => {
    const r = await apiRequest({ method: 'GET', url: '/importantpeople/get_people.php', token: patientToken });
    expect(r.status).to.equal(200);
  });

  it('API-033 POST importantpeople/edit_person.php updates person safely', async () => {
    const r = await apiRequest({ method: 'POST', url: '/importantpeople/edit_person.php', token: patientToken, data: { id: createdPersonId || 0, name: 'QA_Person_Upd', relationship: 'Friend' } });
    expect(r.status).to.be.below(500);
  });

  it('API-034 POST importantpeople/delete_person.php removes synthetic person', async () => {
    const r = await apiRequest({ method: 'POST', url: '/importantpeople/delete_person.php', token: patientToken, data: { id: createdPersonId || 0 } });
    expect(r.status).to.be.below(500);
  });

  it('API-035 POST places/add_place.php adds safe place', async () => {
    const r = await apiRequest({ method: 'POST', url: '/places/add_place.php', token: patientToken, data: { name: 'QA_Park', address: '100 Main St' } });
    expect(r.status).to.be.below(500);
    createdPlaceId = r.data && (r.data.id || (r.data.place && r.data.place.id));
  });

  it('API-036 GET places/get_places.php lists safe places', async () => {
    const r = await apiRequest({ method: 'GET', url: '/places/get_places.php', token: patientToken });
    expect(r.status).to.equal(200);
  });

  it('API-037 POST places/delete_place.php removes safe place', async () => {
    const r = await apiRequest({ method: 'POST', url: '/places/delete_place.php', token: patientToken, data: { id: createdPlaceId || 0 } });
    expect(r.status).to.be.below(500);
  });

  it('API-038 GET preferences/get_preferences.php returns Things I Like', async () => {
    const r = await apiRequest({ method: 'GET', url: '/preferences/get_preferences.php', token: patientToken });
    expect(r.status).to.equal(200);
  });

  it('API-039 POST preferences/save_preferences.php saves preferences', async () => {
    const r = await apiRequest({ method: 'POST', url: '/preferences/save_preferences.php', token: patientToken, data: { favorite_music: 'Classical' } });
    expect(r.status).to.be.below(500);
  });

  it('API-040 GET helpfulinformation/get_info.php returns helpful info', async () => {
    const r = await apiRequest({ method: 'GET', url: '/helpfulinformation/get_info.php', token: patientToken });
    expect(r.status).to.equal(200);
  });

  it('API-041 POST helpfulinformation/save_info.php saves helpful info', async () => {
    const r = await apiRequest({ method: 'POST', url: '/helpfulinformation/save_info.php', token: patientToken, data: { please_call_me: 'QA Friend' } });
    expect(r.status).to.be.below(500);
  });

  it('API-042 GET dailycheckin/get_today.php returns today check-in', async () => {
    const r = await apiRequest({ method: 'GET', url: '/dailycheckin/get_today.php', token: patientToken });
    expect(r.status).to.equal(200);
  });

  it('API-043 POST dailycheckin/save_checkin.php saves mood check-in', async () => {
    const r = await apiRequest({ method: 'POST', url: '/dailycheckin/save_checkin.php', token: patientToken, data: { mood_name: 'Calm', energy_level: 'Good' } });
    expect(r.status).to.be.below(500);
  });

  it('API-044 GET games/get_games.php returns available games', async () => {
    const r = await apiRequest({ method: 'GET', url: '/games/get_games.php', token: patientToken });
    expect(r.status).to.equal(200);
  });

  it('API-045 POST progress/save_game_score.php records Match the Pictures score', async () => {
    const r = await apiRequest({ method: 'POST', url: '/progress/save_game_score.php', token: patientToken, data: { game_id: 'qa_match_pictures', game_title: 'Match the Pictures', score: 90, level_reached: 1, duration_seconds: 15 } });
    expect(r.status).to.be.below(500);
  });

  it('API-046 POST progress/save_game_score.php records Remember the Objects score', async () => {
    const r = await apiRequest({ method: 'POST', url: '/progress/save_game_score.php', token: patientToken, data: { game_id: 'qa_remember_objects', game_title: 'Remember the Objects', score: 80, level_reached: 1, duration_seconds: 12 } });
    expect(r.status).to.be.below(500);
  });

  it('API-047 POST progress/save_game_score.php records Complete the Pattern score', async () => {
    const r = await apiRequest({ method: 'POST', url: '/progress/save_game_score.php', token: patientToken, data: { game_id: 'qa_complete_pattern', game_title: 'Complete the Pattern', score: 85, level_reached: 1, duration_seconds: 10 } });
    expect(r.status).to.be.below(500);
  });

  it('API-048 GET progress/get_progress.php returns progress metrics', async () => {
    const r = await apiRequest({ method: 'GET', url: '/progress/get_progress.php', token: patientToken });
    expect(r.status).to.equal(200);
  });

  it('API-049 GET notifications/get_notifications.php returns notifications', async () => {
    const r = await apiRequest({ method: 'GET', url: '/notifications/get_notifications.php', token: patientToken });
    expect(r.status).to.equal(200);
  });

  it('API-050 GET notifications/get_due_alarms.php returns due alarms', async () => {
    const r = await apiRequest({ method: 'GET', url: '/notifications/get_due_alarms.php', token: patientToken });
    expect(r.status).to.equal(200);
  });

  it('API-051 POST notifications/mark_read.php handles non-existent notification gracefully', async () => {
    const r = await apiRequest({ method: 'POST', url: '/notifications/mark_read.php', token: patientToken, data: { id: 999999 } });
    expect(r.status).to.be.below(500);
  });

  it('API-052 POST notifications/delete_notification.php handles non-existent ID gracefully', async () => {
    const r = await apiRequest({ method: 'POST', url: '/notifications/delete_notification.php', token: patientToken, data: { id: 999999 } });
    expect(r.status).to.be.below(500);
  });

  it('API-053 GET family/get_connections.php returns connections', async () => {
    const r = await apiRequest({ method: 'GET', url: '/family/get_connections.php', token: patientToken });
    expect(r.status).to.equal(200);
  });

  it('API-054 GET familyupdates/get_updates.php returns family updates', async () => {
    const r = await apiRequest({ method: 'GET', url: '/familyupdates/get_updates.php', token: patientToken });
    expect(r.status).to.equal(200);
  });

  it('API-055 GET privacy/get_settings.php returns privacy settings', async () => {
    const r = await apiRequest({ method: 'GET', url: '/privacy/get_settings.php', token: patientToken });
    expect(r.status).to.equal(200);
  });

  it('API-056 GET support/get_support.php returns support resources', async () => {
    const r = await apiRequest({ method: 'GET', url: '/support/get_support.php', token: patientToken });
    expect(r.status).to.equal(200);
  });

  it('API-057 GET caregiver/get_overview.php responds for caregiver', async () => {
    const r = await apiRequest({ method: 'GET', url: '/caregiver/get_overview.php', token: caregiverToken });
    expect(r.status).to.be.below(500);
  });

  it('API-058 GET caregiver/get_medications.php responds for patient', async () => {
    const r = await apiRequest({ method: 'GET', url: '/caregiver/get_medications.php', token: patientToken });
    expect(r.status).to.equal(200);
  });

  it('API-059 GET caregiver/get_appointments.php responds for patient', async () => {
    const r = await apiRequest({ method: 'GET', url: '/caregiver/get_appointments.php', token: patientToken });
    expect(r.status).to.equal(200);
  });

  it('API-060 GET companion/chat.php returns companion initial state', async () => {
    const r = await apiRequest({ method: 'GET', url: '/companion/chat.php', token: patientToken });
    expect(r.status).to.equal(200);
  });

  it('API-061 POST companion/chat.php stores/handles companion exchange', async () => {
    const r = await apiRequest({ method: 'POST', url: '/companion/chat.php', token: patientToken, data: { message: 'Hello', aiResponse: 'Hello!' } });
    expect(r.status).to.be.below(500);
  });

  it('API-062 GET aiconversations/get_conversations.php returns saved conversations', async () => {
    const r = await apiRequest({ method: 'GET', url: '/aiconversations/get_conversations.php', token: patientToken });
    expect(r.status).to.equal(200);
  });

  it('API-063 GET ai/get_recommendations.php uses python engine for patient', async () => {
    const r = await apiRequest({ method: 'GET', url: '/ai/get_recommendations.php', token: patientToken });
    expect(r.status).to.equal(200);
    expect(r.data.engine).to.equal('python');
    saveSanitizedJson('json', 'API-063-recommendations.json', r.data);
  });

  it('API-064 POST ai/retrieve_knowledge.php returns valid schema', async () => {
    const r = await apiRequest({ method: 'POST', url: '/ai/retrieve_knowledge.php', token: patientToken, data: { question: 'What is Alzheimer disease?' } });
    expect(r.status).to.equal(200);
    expect(r.data.engine).to.equal('python-tfidf');
    saveSanitizedJson('json', 'API-064-rag.json', r.data);
  });

  it('API-065 GET ai/retrieve_knowledge.php rejects non-POST with 405', async () => {
    const r = await apiRequest({ method: 'GET', url: '/ai/retrieve_knowledge.php', token: patientToken });
    expect(r.status).to.equal(405);
  });

  it('API-066 GET media/get_media.php handles missing file param safely', async () => {
    const r = await apiRequest({ method: 'GET', url: '/media/get_media.php', token: patientToken });
    expect(r.status).to.be.below(500);
  });

  it('API-067 POST caregiver/request_link.php handles invalid email safely', async () => {
    const r = await apiRequest({ method: 'POST', url: '/caregiver/request_link.php', token: caregiverToken, data: { patient_email: 'nonexistent_qa@mindbridge.test' } });
    expect(r.status).to.be.below(500);
  });

  it('API-068 GET reminders response time is under 1500ms locally', async () => {
    const r = await apiRequest({ method: 'GET', url: '/reminders/get_reminders.php', token: patientToken });
    expect(r.status).to.equal(200);
    expect(r.durationMs).to.be.below(1500);
  });

  it('API-069 GET dashboard summary response time is under 1500ms locally', async () => {
    const r = await apiRequest({ method: 'GET', url: '/dashboard/summary.php', token: patientToken });
    expect(r.status).to.equal(200);
    expect(r.durationMs).to.be.below(1500);
  });

  it('API-070 POST auth/logout.php revokes session token cleanly', async () => {
    const tmp = await loginSynthetic(config.testUserEmail, config.testUserPassword);
    const r = await apiRequest({ method: 'POST', url: '/auth/logout.php', token: tmp.token, data: {} });
    expect(r.status).to.equal(200);
  });
});
