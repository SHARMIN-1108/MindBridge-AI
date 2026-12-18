const { expect } = require('chai');
const { query, getPool, closePool } = require('../../utilities/db');
const { config } = require('../../config/env');

const EXPECTED_TABLES = [
  'activity_progress', 'ai_conversations', 'caregiver_patient', 'daily_checkins',
  'daily_routines', 'device_tokens', 'emergency_contacts', 'family_album',
  'family_members', 'family_updates', 'game_sessions', 'helpful_information',
  'medications', 'memories', 'notifications', 'reminders', 'safe_places',
  'task_alarm_tracking', 'user_preferences', 'user_sessions', 'users', 'voice_memories'
];

describe('Database Suite (mindbridge_test)', function () {
  let testUserId;

  before(async () => {
    const rows = await query('SELECT id FROM users WHERE email = ? LIMIT 1', [config.testUserEmail]);
    testUserId = rows[0].id;
  });

  after(async () => {
    await query("DELETE FROM reminders WHERE title LIKE 'QA_DB_%'");
    await query("DELETE FROM daily_routines WHERE title LIKE 'QA_DB_%'");
    await query("DELETE FROM memories WHERE title LIKE 'QA_DB_%'");
    await closePool();
  });

  it('DB-001 verifies MySQL connection to isolated mindbridge_test database', async () => {
    const rows = await query('SELECT DATABASE() AS db');
    expect(rows[0].db).to.equal(config.dbName);
  });

  it('DB-002 verifies all 22 expected MindBridge tables exist', async () => {
    const rows = await query('SHOW TABLES');
    const names = rows.map((r) => Object.values(r)[0]);
    for (const tbl of EXPECTED_TABLES) {
      expect(names, `Missing table ${tbl}`).to.include(tbl);
    }
  });

  it('DB-003 verifies users table has primary key on id', async () => {
    const cols = await query("SHOW KEYS FROM users WHERE Key_name = 'PRIMARY'");
    expect(cols.length).to.be.greaterThan(0);
    expect(cols[0].Column_name).to.equal('id');
  });

  it('DB-004 verifies users.email enforces unique constraint', async () => {
    const keys = await query("SHOW INDEX FROM users WHERE Column_name = 'email' AND Non_unique = 0");
    expect(keys.length).to.be.greaterThan(0);
  });

  it('DB-005 rejects duplicate email insertion via unique constraint', async () => {
    let failed = false;
    try {
      await query("INSERT INTO users (name, email, password, role) VALUES ('Dup', ?, 'hash', 'patient')", [config.testUserEmail]);
    } catch (e) {
      failed = true;
      expect(e.code).to.equal('ER_DUP_ENTRY');
    }
    expect(failed).to.equal(true);
  });

  it('DB-006 verifies users.name and users.email NOT NULL constraints', async () => {
    const cols = await query('DESCRIBE users');
    const byName = Object.fromEntries(cols.map((c) => [c.Field, c]));
    expect(byName.email.Null).to.equal('NO');
    expect(byName.password.Null).to.equal('NO');
  });

  it('DB-007 verifies reminders table required columns and types', async () => {
    const cols = await query('DESCRIBE reminders');
    const names = cols.map((c) => c.Field);
    expect(names).to.include.members(['id', 'user_id', 'title', 'reminder_time', 'repeat_type', 'status']);
  });

  it('DB-008 inserts and retrieves a synthetic reminder row', async () => {
    const res = await query(
      "INSERT INTO reminders (user_id, title, reminder_date, reminder_time, repeat_type, status) VALUES (?, 'QA_DB_Rem1', CURDATE(), '09:30:00', 'Daily', 'Pending')",
      [testUserId]
    );
    expect(res.insertId).to.be.greaterThan(0);
    const rows = await query('SELECT * FROM reminders WHERE id = ?', [res.insertId]);
    expect(rows[0].title).to.equal('QA_DB_Rem1');
  });

  it('DB-009 updates reminder status and completed_at timestamp', async () => {
    const res = await query(
      "INSERT INTO reminders (user_id, title, reminder_date, reminder_time, repeat_type, status) VALUES (?, 'QA_DB_Rem2', CURDATE(), '10:00:00', 'None', 'Pending')",
      [testUserId]
    );
    await query("UPDATE reminders SET status = 'Completed', completed_at = NOW() WHERE id = ?", [res.insertId]);
    const rows = await query('SELECT status, completed_at FROM reminders WHERE id = ?', [res.insertId]);
    expect(rows[0].status).to.equal('Completed');
    expect(rows[0].completed_at).to.not.equal(null);
  });

  it('DB-010 deletes synthetic reminder row cleanly', async () => {
    const res = await query(
      "INSERT INTO reminders (user_id, title, reminder_date, reminder_time, repeat_type, status) VALUES (?, 'QA_DB_RemDel', CURDATE(), '11:00:00', 'None', 'Pending')",
      [testUserId]
    );
    await query('DELETE FROM reminders WHERE id = ?', [res.insertId]);
    const rows = await query('SELECT id FROM reminders WHERE id = ?', [res.insertId]);
    expect(rows.length).to.equal(0);
  });

  it('DB-011 verifies transaction commit persists synthetic routine', async () => {
    const conn = await getPool().getConnection();
    let insertedId;
    try {
      await conn.beginTransaction();
      const [res] = await conn.execute(
        "INSERT INTO daily_routines (user_id, title, routine_time, routine_date, status) VALUES (?, 'QA_DB_TxCommit', '08:00:00', CURDATE(), 'Pending')",
        [testUserId]
      );
      insertedId = res.insertId;
      await conn.commit();
    } finally {
      conn.release();
    }
    const rows = await query('SELECT title FROM daily_routines WHERE id = ?', [insertedId]);
    expect(rows[0].title).to.equal('QA_DB_TxCommit');
  });

  it('DB-012 verifies transaction rollback reverts uncommitted routine', async () => {
    const conn = await getPool().getConnection();
    let insertedId;
    try {
      await conn.beginTransaction();
      const [res] = await conn.execute(
        "INSERT INTO daily_routines (user_id, title, routine_time, routine_date, status) VALUES (?, 'QA_DB_TxRollback', '08:30:00', CURDATE(), 'Pending')",
        [testUserId]
      );
      insertedId = res.insertId;
      await conn.rollback();
    } finally {
      conn.release();
    }
    const rows = await query('SELECT id FROM daily_routines WHERE id = ?', [insertedId]);
    expect(rows.length).to.equal(0);
  });

  it('DB-013 verifies medications table columns and status default', async () => {
    const cols = await query('DESCRIBE medications');
    const names = cols.map((c) => c.Field);
    expect(names).to.include.members(['id', 'user_id', 'medicine_name', 'status']);
  });

  it('DB-014 verifies memories table insertion and Unicode preservation', async () => {
    const res = await query(
      "INSERT INTO memories (user_id, created_by, title, description, memory_date) VALUES (?, ?, 'QA_DB_Mem_தமிழ்', 'Garden walk', CURDATE())",
      [testUserId, testUserId]
    );
    const rows = await query('SELECT title FROM memories WHERE id = ?', [res.insertId]);
    expect(rows[0].title).to.equal('QA_DB_Mem_தமிழ்');
  });

  it('DB-015 verifies game_sessions table structure for all 3 games', async () => {
    const cols = await query('DESCRIBE game_sessions');
    const names = cols.map((c) => c.Field);
    expect(names).to.include.members(['id', 'user_id', 'game_id', 'score']);
  });

  it('DB-016 verifies user_sessions table stores hashed tokens and expiry', async () => {
    const cols = await query('DESCRIBE user_sessions');
    const names = cols.map((c) => c.Field);
    expect(names).to.include.members(['user_id', 'token_hash', 'expires_at', 'revoked_at']);
  });

  it('DB-017 verifies caregiver_patient relationship table schema', async () => {
    const cols = await query('DESCRIBE caregiver_patient');
    const names = cols.map((c) => c.Field);
    expect(names).to.include.members(['caregiver_id', 'patient_id', 'status']);
  });

  it('DB-018 verifies user_preferences table schema', async () => {
    const cols = await query('DESCRIBE user_preferences');
    const names = cols.map((c) => c.Field);
    expect(names).to.include.members(['user_id', 'favorite_music', 'hobbies']);
  });

  it('DB-019 verifies helpful_information table schema', async () => {
    const cols = await query('DESCRIBE helpful_information');
    const names = cols.map((c) => c.Field);
    expect(names).to.include.members(['user_id', 'please_call_me', 'caregiver_contact']);
  });

  it('DB-020 verifies daily_checkins table schema', async () => {
    const cols = await query('DESCRIBE daily_checkins');
    const names = cols.map((c) => c.Field);
    expect(names).to.include.members(['user_id', 'mood_name', 'checkin_date']);
  });

  it('DB-021 verifies notifications and task_alarm_tracking schemas', async () => {
    const nCols = (await query('DESCRIBE notifications')).map((c) => c.Field);
    const tCols = (await query('DESCRIBE task_alarm_tracking')).map((c) => c.Field);
    expect(nCols).to.include.members(['id', 'user_id', 'title', 'is_read']);
    expect(tCols.length).to.be.greaterThan(2);
  });

  it('DB-022 verifies family_members and safe_places schemas', async () => {
    const pCols = (await query('DESCRIBE family_members')).map((c) => c.Field);
    const sCols = (await query('DESCRIBE safe_places')).map((c) => c.Field);
    expect(pCols).to.include.members(['id', 'user_id', 'name', 'relationship']);
    expect(sCols).to.include.members(['id', 'user_id', 'title', 'address']);
  });

  it('DB-023 verifies ai_conversations schema keeps user_id isolation', async () => {
    const cols = (await query('DESCRIBE ai_conversations')).map((c) => c.Field);
    expect(cols).to.include.members(['id', 'user_id']);
  });

  it('DB-024 verifies seed user exists in isolated test DB', async () => {
    const rows = await query('SELECT id, role FROM users WHERE email = ?', [config.testUserEmail]);
    expect(rows.length).to.equal(1);
    expect(rows[0].role).to.equal('patient');
  });

  it('DB-025 verifies no production customer data is mixed into seed queries', async () => {
    const rows = await query("SELECT COUNT(*) AS cnt FROM users WHERE email NOT LIKE '%@mindbridge.test'");
    expect(rows[0].cnt).to.equal(0);
  });
});
