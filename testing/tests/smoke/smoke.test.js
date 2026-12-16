const { expect } = require('chai');
const axios = require('axios');
const { config } = require('../../config/env');
const { query, closePool } = require('../../utilities/db');
const { loginSynthetic, apiRequest } = require('../../utilities/http');

describe('Smoke Suite', function () {
  after(async () => {
    await closePool();
  });

  it('SMK-001 isolated test database is reachable', async () => {
    const rows = await query('SELECT 1 AS alive');
    expect(rows[0].alive).to.equal(1);
  });

  it('SMK-002 web application serves HTTP 200', async () => {
    const res = await axios.get(config.webBaseUrl, { timeout: 5000 });
    expect(res.status).to.equal(200);
  });

  it('SMK-003 synthetic patient login returns Bearer token', async () => {
    const auth = await loginSynthetic(config.testUserEmail, config.testUserPassword);
    expect(auth.status).to.equal(200);
    expect(auth.token).to.be.a('string').and.not.be.empty;
  });

  it('SMK-004 RAG knowledge endpoint rejects unauthenticated and accepts authenticated POST', async () => {
    const unauth = await apiRequest({ method: 'POST', url: '/ai/retrieve_knowledge.php', data: { question: 'What is dementia?' } });
    expect(unauth.status).to.equal(401);

    const auth = await loginSynthetic();
    const ok = await apiRequest({
      method: 'POST',
      url: '/ai/retrieve_knowledge.php',
      token: auth.token,
      data: { question: 'What is dementia?' }
    });
    expect(ok.status).to.equal(200);
    expect(ok.data.success).to.equal(true);
  });
});
