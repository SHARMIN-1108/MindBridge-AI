const autocannon = require('autocannon');
const { expect } = require('chai');
const { config } = require('../../config/env');
const { loginSynthetic } = require('../../utilities/http');
const { saveSanitizedJson } = require('../../utilities/evidence');

function runLoad({ id, title, url, method = 'GET', token = null, body = undefined, connections = 2, duration = 2, maxP95Ms = 2000 }) {
  return new Promise((resolve, reject) => {
    const headers = { 'Content-Type': 'application/json' };
    if (token) headers.Authorization = `Bearer ${token}`;
    autocannon(
      {
        url: `${config.apiBaseUrl}${url}`,
        method,
        headers,
        body: body ? JSON.stringify(body) : undefined,
        connections,
        duration
      },
      (err, result) => {
        if (err) return reject(err);
        const summary = {
          id,
          title,
          url,
          requests: result.requests.total,
          rps: result.requests.average,
          non2xx: result.non2xx,
          errors: result.errors,
          minMs: result.latency.min,
          avgMs: result.latency.average,
          p50Ms: result.latency.p50,
          p95Ms: result.latency.p97_5,
          p99Ms: result.latency.p99,
          maxMs: result.latency.max,
          maxP95Ms
        };
        saveSanitizedJson('performance', `${id}-results.json`, summary);
        resolve(summary);
      }
    );
  });
}

describe('Backend Performance & Load Suite (15 bounded scenarios)', function () {
  this.timeout(60000);
  let token;

  before(async () => {
    const auth = await loginSynthetic(config.testUserEmail, config.testUserPassword);
    token = auth.token;
  });

  it('PERF-001 auth/login.php single-connection baseline', async () => {
    const s = await runLoad({ id: 'PERF-001', title: 'Login Baseline', url: '/auth/login.php', method: 'POST', body: { email: config.testUserEmail, password: config.testUserPassword }, connections: 1, duration: 2 });
    expect(s.errors).to.equal(0);
    expect(s.p95Ms).to.be.below(2000);
  });

  it('PERF-002 reminders/get_reminders.php read performance', async () => {
    const s = await runLoad({ id: 'PERF-002', title: 'Get Reminders', url: '/reminders/get_reminders.php', token, connections: 2, duration: 2 });
    expect(s.errors).to.equal(0);
    expect(s.p95Ms).to.be.below(2000);
  });

  it('PERF-003 schedule/get_schedule.php read performance', async () => {
    const s = await runLoad({ id: 'PERF-003', title: 'Get Schedule', url: '/schedule/get_schedule.php', token, connections: 2, duration: 2 });
    expect(s.errors).to.equal(0);
    expect(s.p95Ms).to.be.below(2000);
  });

  it('PERF-004 dashboard/summary.php read performance', async () => {
    const s = await runLoad({ id: 'PERF-004', title: 'Dashboard Summary', url: '/dashboard/summary.php', token, connections: 2, duration: 2 });
    expect(s.errors).to.equal(0);
    expect(s.p95Ms).to.be.below(2000);
  });

  it('PERF-005 memories/get_memories.php read performance', async () => {
    const s = await runLoad({ id: 'PERF-005', title: 'Get Memories', url: '/memories/get_memories.php', token, connections: 2, duration: 2 });
    expect(s.errors).to.equal(0);
  });

  it('PERF-006 caregiver/get_medications.php read performance', async () => {
    const s = await runLoad({ id: 'PERF-006', title: 'Get Medications', url: '/caregiver/get_medications.php', token, connections: 2, duration: 2 });
    expect(s.errors).to.equal(0);
  });

  it('PERF-007 caregiver/get_appointments.php read performance', async () => {
    const s = await runLoad({ id: 'PERF-007', title: 'Get Appointments', url: '/caregiver/get_appointments.php', token, connections: 2, duration: 2 });
    expect(s.errors).to.equal(0);
  });

  it('PERF-008 notifications/get_notifications.php read performance', async () => {
    const s = await runLoad({ id: 'PERF-008', title: 'Get Notifications', url: '/notifications/get_notifications.php', token, connections: 2, duration: 2 });
    expect(s.errors).to.equal(0);
  });

  it('PERF-009 progress/get_progress.php read performance', async () => {
    const s = await runLoad({ id: 'PERF-009', title: 'Get Progress', url: '/progress/get_progress.php', token, connections: 2, duration: 2 });
    expect(s.errors).to.equal(0);
  });

  it('PERF-010 preferences/get_preferences.php read performance', async () => {
    const s = await runLoad({ id: 'PERF-010', title: 'Get Preferences', url: '/preferences/get_preferences.php', token, connections: 2, duration: 2 });
    expect(s.errors).to.equal(0);
  });

  it('PERF-011 companion/chat.php GET state performance', async () => {
    const s = await runLoad({ id: 'PERF-011', title: 'Companion State', url: '/companion/chat.php', token, connections: 2, duration: 2 });
    expect(s.errors).to.equal(0);
  });

  it('PERF-012 ai/get_recommendations.php Python-PHP bridge latency', async () => {
    const s = await runLoad({ id: 'PERF-012', title: 'AI Recommendations', url: '/ai/get_recommendations.php', token, connections: 1, duration: 2, maxP95Ms: 4000 });
    expect(s.errors).to.equal(0);
  });

  it('PERF-013 ai/retrieve_knowledge.php RAG Python-PHP bridge latency', async () => {
    const s = await runLoad({ id: 'PERF-013', title: 'RAG Retrieval', url: '/ai/retrieve_knowledge.php', method: 'POST', token, body: { question: 'What is dementia?' }, connections: 1, duration: 2, maxP95Ms: 4000 });
    expect(s.errors).to.equal(0);
  });

  it('PERF-014 controlled concurrency increase (5 connections) on dashboard summary', async () => {
    const s = await runLoad({ id: 'PERF-014', title: '5-Conn Summary', url: '/dashboard/summary.php', token, connections: 5, duration: 2 });
    expect(s.errors).to.equal(0);
  });

  it('PERF-015 recovery check after concurrent workload', async () => {
    const s = await runLoad({ id: 'PERF-015', title: 'Post-Load Recovery', url: '/reminders/get_reminders.php', token, connections: 1, duration: 2 });
    expect(s.errors).to.equal(0);
    expect(s.non2xx).to.equal(0);
  });
});
