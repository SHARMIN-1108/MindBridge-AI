const fs = require('fs');
const { execSync } = require('child_process');
const axios = require('axios');
const { config, assertSafeTestEnvironment } = require('../config/env');
const { query, closePool } = require('../utilities/db');
const { checkAppiumReady } = require('../utilities/appiumHelper');

async function main() {
  assertSafeTestEnvironment();
  const checks = [];

  checks.push({ name: 'Node.js', status: 'OK', detail: process.version });

  try {
    await query('SELECT 1 AS ok');
    const tables = await query('SHOW TABLES');
    checks.push({ name: `MySQL (${config.dbName})`, status: 'OK', detail: `${tables.length} tables ready` });
  } catch (err) {
    checks.push({ name: `MySQL (${config.dbName})`, status: 'FAIL', detail: err.message });
  }

  try {
    const r = await axios.get(`${config.apiBaseUrl}/auth/login.php`, { timeout: 4000, validateStatus: () => true });
    checks.push({ name: 'PHP Backend API', status: r.status < 500 ? 'OK' : 'WARN', detail: `HTTP ${r.status}` });
  } catch (err) {
    checks.push({ name: 'PHP Backend API', status: 'FAIL', detail: err.message });
  }

  try {
    const r = await axios.get(config.webBaseUrl, { timeout: 4000, validateStatus: () => true });
    checks.push({ name: 'Web App (Vite)', status: r.status === 200 ? 'OK' : 'WARN', detail: `HTTP ${r.status}` });
  } catch (err) {
    checks.push({ name: 'Web App (Vite)', status: 'FAIL', detail: err.message });
  }

  const apkExists = fs.existsSync(config.androidAppPath);
  checks.push({ name: 'Android Debug APK', status: apkExists ? 'OK' : 'WARN', detail: apkExists ? config.androidAppPath : 'Missing' });

  try {
    const adbPath = `${process.env.LOCALAPPDATA}\\Android\\Sdk\\platform-tools\\adb.exe`;
    const out = execSync(`"${adbPath}" devices`, { encoding: 'utf8' });
    const hasDevice = out.split('\n').some((l) => l.includes('\tdevice'));
    checks.push({ name: 'ADB Device', status: hasDevice ? 'OK' : 'WARN', detail: hasDevice ? config.androidDeviceName : 'No device connected' });
  } catch {
    checks.push({ name: 'ADB Device', status: 'WARN', detail: 'ADB check failed' });
  }

  const appiumReady = await checkAppiumReady();
  checks.push({ name: 'Appium Server', status: appiumReady ? 'OK' : 'WARN', detail: appiumReady ? config.appiumServerUrl : 'Not running (Android UI tests will mark BLOCKED)' });

  console.table(checks);
  await closePool();

  const hardFails = checks.filter((c) => c.status === 'FAIL');
  if (hardFails.length > 0) {
    process.exitCode = 1;
  }
}

main();
