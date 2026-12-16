const axios = require('axios');
const { config, assertSafeTestEnvironment } = require('../config/env');

assertSafeTestEnvironment();

const api = axios.create({
  baseURL: config.apiBaseUrl,
  timeout: config.testTimeout,
  validateStatus: () => true
});

async function apiRequest({ method = 'GET', url, data = undefined, params = undefined, token = null, headers = {} }) {
  const start = Date.now();
  const reqHeaders = { ...headers };
  if (token) {
    reqHeaders.Authorization = `Bearer ${token}`;
  }
  const res = await api.request({ method, url, data, params, headers: reqHeaders });
  res.durationMs = Date.now() - start;
  return res;
}

async function loginSynthetic(email = config.testUserEmail, password = config.testUserPassword) {
  const res = await apiRequest({
    method: 'POST',
    url: '/auth/login.php',
    data: { email, password, device_label: 'qa-automation' }
  });
  return {
    status: res.status,
    data: res.data,
    token: res.data && res.data.token ? res.data.token : null,
    user: res.data && res.data.user ? res.data.user : null
  };
}

module.exports = { api, apiRequest, loginSynthetic };
