const axios = require('axios');
const { config, assertSafeTestEnvironment } = require('../config/env');
const { query, closePool } = require('../utilities/db');

async function ensureSyntheticUser(name, email, password, role) {
  // Seed into isolated mindbridge_test DB
  const existingTest = await query('SELECT id FROM users WHERE email = ? LIMIT 1', [email]);
  const bcryptLike = '$2y$10$92IXUNpkjO0rOQ5byMi.Ye4oKoEa3Ro9llC/.og/at2.uheWG/igi';
  if (existingTest.length === 0) {
    await query(
      'INSERT INTO users (name, email, password, role, created_at) VALUES (?, ?, ?, ?, NOW())',
      [name, email, bcryptLike, role]
    );
  }

  // Also ensure synthetic QA accounts exist via auth/signup.php on local dev API if not yet registered
  const loginRes = await axios.post(
    `${config.apiBaseUrl}/auth/login.php`,
    { email, password },
    { validateStatus: () => true }
  );
  if (loginRes.data && loginRes.data.success && loginRes.data.token) {
    return loginRes.data;
  }
  await axios.post(
    `${config.apiBaseUrl}/auth/signup.php`,
    { name, email, password, role },
    { validateStatus: () => true }
  );
  const loginAfter = await axios.post(
    `${config.apiBaseUrl}/auth/login.php`,
    { email, password },
    { validateStatus: () => true }
  );
  return loginAfter.data;
}

async function main() {
  assertSafeTestEnvironment();
  const patient = await ensureSyntheticUser('QA Synthetic Patient', config.testUserEmail, config.testUserPassword, 'patient');
  const caregiver = await ensureSyntheticUser('QA Synthetic Caregiver', config.testAdminEmail, config.testAdminPassword, 'caregiver');

  // Seed sample synthetic rows in mindbridge_test
  const pRows = await query('SELECT id FROM users WHERE email = ? LIMIT 1', [config.testUserEmail]);
  const pid = pRows[0].id;
  const remExisting = await query('SELECT id FROM reminders WHERE user_id = ? LIMIT 1', [pid]);
  if (remExisting.length === 0) {
    await query(
      "INSERT INTO reminders (user_id, title, reminder_date, reminder_time, repeat_type, status) VALUES (?, 'QA Synthetic Walk', CURDATE(), '17:00:00', 'Daily', 'Pending')",
      [pid]
    );
  }
  console.log(`Seeded synthetic QA accounts: patient=${Boolean(patient && patient.token)}, caregiver=${Boolean(caregiver && caregiver.token)}, testDbUserId=${pid}`);
  await closePool();
}

main().catch(async (err) => {
  console.error('Seed error:', err.message);
  await closePool();
  process.exit(1);
});
