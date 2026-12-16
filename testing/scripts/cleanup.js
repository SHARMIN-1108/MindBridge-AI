const { assertSafeTestEnvironment } = require('../config/env');
const { query, closePool } = require('../utilities/db');

async function main() {
  assertSafeTestEnvironment();
  await query("DELETE FROM reminders WHERE title LIKE 'QA_%' OR title LIKE 'QA %'");
  await query("DELETE FROM daily_routines WHERE title LIKE 'QA_%'");
  await query("DELETE FROM memories WHERE title LIKE 'QA_%'");
  await query("DELETE FROM family_members WHERE name LIKE 'QA_%'");
  await query("DELETE FROM safe_places WHERE title LIKE 'QA_%'");
  await query("DELETE FROM game_sessions WHERE game_id LIKE 'qa_%'");
  await query("DELETE FROM user_sessions WHERE device_label = 'qa-automation'");
  await query("DELETE FROM users WHERE email LIKE 'qa_dyn_%@mindbridge.test'");
  console.log('Cleaned synthetic QA test records in mindbridge_test.');
  await closePool();
}

main().catch(async (err) => {
  console.error('Cleanup error:', err.message);
  await closePool();
  process.exit(1);
});
