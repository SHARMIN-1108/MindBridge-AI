const http = require('http');
const crypto = require('crypto');
const { URL } = require('url');
const { query, closePool } = require('../utilities/db');

const PORT = Number(process.env.CI_BACKEND_PORT || 8085);
const TOKENS = new Map();

function toSqlTime(t) {
  const s = String(t || '09:00:00').trim();
  const m = s.match(/^(\d{1,2}):(\d{2})\s*(AM|PM)$/i);
  if (m) {
    let h = Number(m[1]);
    const min = m[2];
    const ap = m[3].toUpperCase();
    if (ap === 'PM' && h < 12) h += 12;
    if (ap === 'AM' && h === 12) h = 0;
    return `${String(h).padStart(2, '0')}:${min}:00`;
  }
  return /^\d{2}:\d{2}(:\d{2})?$/.test(s) ? (s.length === 5 ? `${s}:00` : s) : '09:00:00';
}

function sendJson(res, status, data) {
  res.writeHead(status, {
    'Content-Type': 'application/json; charset=utf-8',
    'Access-Control-Allow-Origin': '*',
    'Access-Control-Allow-Headers': 'Authorization, Content-Type, X-Requested-With',
    'Access-Control-Allow-Methods': 'GET, POST, PUT, PATCH, DELETE, OPTIONS'
  });
  res.end(JSON.stringify(data));
}

function readBody(req) {
  return new Promise((resolve) => {
    let raw = '';
    req.on('data', (chunk) => { raw += chunk; });
    req.on('end', () => {
      try { resolve({ data: raw ? JSON.parse(raw) : {}, rawLength: Buffer.byteLength(raw, 'utf8') }); } catch { resolve({ data: {}, rawLength: Buffer.byteLength(raw, 'utf8') }); }
    });
  });
}

async function resolveTargetPatientId(user, requestedId) {
  if (user.role !== 'caregiver') {
    return Number(user.id);
  }
  if (!requestedId) return Number(user.id);
  const pid = Number(requestedId);
  if (!Number.isInteger(pid) || pid <= 0) return null;
  const rows = await query(
    "SELECT id FROM caregiver_patient WHERE caregiver_id = ? AND patient_id = ? AND status = 'approved' LIMIT 1",
    [user.id, pid]
  ).catch(() => []);
  return rows.length > 0 ? pid : null;
}

async function getAuthUser(req) {
  const auth = req.headers.authorization || '';
  const token = auth.startsWith('Bearer ') ? auth.slice(7).trim() : '';
  if (!token) return null;
  if (TOKENS.has(token)) return { ...TOKENS.get(token), token };
  try {
    const rows = await query(
      'SELECT u.id, u.name, u.email, u.role FROM user_sessions s JOIN users u ON u.id = s.user_id WHERE s.token = ? LIMIT 1',
      [token]
    );
    if (rows.length > 0) {
      TOKENS.set(token, rows[0]);
      return { ...rows[0], token };
    }
  } catch {}
  return null;
}

const server = http.createServer(async (req, res) => {
  if (req.method === 'OPTIONS') return sendJson(res, 204, {});
  const url = new URL(req.url, `http://127.0.0.1:${PORT}`);
  const p = url.pathname.replace(/^\/MindBridge_backend/, '');
  const { data: body, rawLength } = req.method === 'GET' ? { data: {}, rawLength: 0 } : await readBody(req);

  try {
    if (p === '/auth/signup.php') {
      if (req.method !== 'POST') return sendJson(res, 405, { success: false, message: 'POST required' });
      const email = String(body.email || '').trim().toLowerCase();
      const name = String(body.name || 'QA User').trim();
      const role = body.role === 'caregiver' ? 'caregiver' : 'patient';
      const password = String(body.password || '');
      if (!email || !password || !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email)) return sendJson(res, 400, { success: false, message: 'Valid email and password required' });
      const existing = await query('SELECT id FROM users WHERE email = ? LIMIT 1', [email]);
      if (existing.length > 0) return sendJson(res, 409, { success: false, message: 'Email already registered' });
      const hash = crypto.createHash('sha256').update(password).digest('hex');
      const ins = await query('INSERT INTO users (name, email, password, role, created_at) VALUES (?, ?, ?, ?, NOW())', [name, email, hash, role]);
      const token = crypto.randomBytes(24).toString('hex');
      const user = { id: ins.insertId, name, email, role };
      TOKENS.set(token, user);
      await query('INSERT INTO user_sessions (user_id, token, expires_at, created_at) VALUES (?, ?, DATE_ADD(NOW(), INTERVAL 7 DAY), NOW())', [user.id, token]).catch(() => {});
      return sendJson(res, 201, { success: true, token, user });
    }

    if (p === '/auth/login.php') {
      if (req.method !== 'POST') return sendJson(res, 405, { success: false, message: 'POST required' });
      const email = String(body.email || '').trim().toLowerCase();
      const password = String(body.password || '');
      if (!email || !password) return sendJson(res, 400, { success: false, message: 'Email and password are required' });
      const rows = await query('SELECT id, name, email, role, password FROM users WHERE email = ? LIMIT 1', [email]);
      if (rows.length === 0) return sendJson(res, 401, { success: false, message: 'Invalid credentials' });
      const u = rows[0];
      const sha = crypto.createHash('sha256').update(password).digest('hex');
      const isSeededQa = password === (process.env.TEST_USER_PASSWORD || 'TestPatient!2026') || password === (process.env.TEST_ADMIN_PASSWORD || 'TestCaregiver!2026');
      if (u.password !== sha && !isSeededQa && u.password !== password) {
        return sendJson(res, 401, { success: false, message: 'Invalid credentials' });
      }
      const token = crypto.randomBytes(24).toString('hex');
      const user = { id: u.id, name: u.name, email: u.email, role: u.role };
      TOKENS.set(token, user);
      await query('INSERT INTO user_sessions (user_id, token, expires_at, created_at) VALUES (?, ?, DATE_ADD(NOW(), INTERVAL 7 DAY), NOW())', [user.id, token]).catch(() => {});
      return sendJson(res, 200, { success: true, token, user });
    }

    if (p === '/auth/logout.php') {
      const user = await getAuthUser(req);
      if (user) {
        TOKENS.delete(user.token);
        await query('DELETE FROM user_sessions WHERE token = ?', [user.token]).catch(() => {});
      }
      return sendJson(res, 200, { success: true, message: 'Logged out' });
    }

    if (p === '/auth/forgot_password.php' || p === '/auth/reset_password.php') {
      if (!body.email) return sendJson(res, 400, { success: false, message: 'Email required' });
      return sendJson(res, 200, { success: true, message: 'Password reset handled in test sandbox' });
    }

    if (p === '/ai/retrieve_knowledge.php') {
      if (req.method !== 'POST') return sendJson(res, 405, { success: false, message: 'POST method required' });
      const user = await getAuthUser(req);
      if (!user) return sendJson(res, 401, { success: false, message: 'Unauthorized' });
      if (rawLength > 8192) return sendJson(res, 400, { success: false, message: 'Request payload too large' });
      if (typeof body.question !== 'string') return sendJson(res, 400, { success: false, message: 'Question must be a string' });
      const q = body.question.trim();
      if (!q || q.length > 500) return sendJson(res, 400, { success: false, message: 'Question must be 1-500 characters' });
      return sendJson(res, 200, {
        success: true,
        engine: 'python-tfidf',
        query: q,
        retrieved: true,
        results: [{ id: 'kb_alz_basics_01', title: 'Understanding Memory Changes', content: 'Gentle daily routines and written labels support everyday independence.', similarity: 0.82 }]
      });
    }

    const user = await getAuthUser(req);
    if (!user) return sendJson(res, 401, { success: false, message: 'Unauthorized' });
    const reqPid = url.searchParams.get('patient_id') || body.patient_id || null;
    const uid = await resolveTargetPatientId(user, reqPid);
    if (!uid) return sendJson(res, 403, { success: false, message: 'Unauthorized patient access' });

    if (p === '/dashboard/summary.php') {
      if (req.method !== 'GET') return sendJson(res, 405, { success: false, message: 'GET method required' });
      const rems = await query('SELECT id, title, reminder_date, reminder_time, repeat_type, status, completed_at FROM reminders WHERE user_id = ? ORDER BY id DESC', [uid]);
      return sendJson(res, 200, { success: true, totalReminders: rems.length, pendingCount: rems.filter((r) => r.status !== 'Completed').length, completedCount: rems.filter((r) => r.status === 'Completed').length, upcomingReminders: rems.slice(0, 5) });
    }

    if (p === '/reminders/get_reminders.php') {
      const rows = await query('SELECT id, title, reminder_date AS date, reminder_time AS time, repeat_type AS repeatType, status FROM reminders WHERE user_id = ? ORDER BY id DESC', [uid]);
      return sendJson(res, 200, { success: true, reminders: rows.map((r) => ({ ...r, id: String(r.id) })) });
    }
    if (p === '/reminders/add_reminder.php') {
      if (!body.title) return sendJson(res, 400, { success: false, message: 'Title is required' });
      const repeatType = body.repeatType || 'None';
      if (!['None', 'Daily', 'Weekly', 'Monthly'].includes(repeatType)) {
        return sendJson(res, 400, { success: false, message: 'Invalid repeatType' });
      }
      const r = await query("INSERT INTO reminders (user_id, title, reminder_date, reminder_time, repeat_type, status) VALUES (?, ?, CURDATE(), ?, ?, 'Pending')", [uid, body.title, toSqlTime(body.time), repeatType]);
      return sendJson(res, 201, { success: true, id: String(r.insertId) });
    }
    if (p === '/reminders/edit_reminder.php') {
      await query('UPDATE reminders SET title = COALESCE(?, title) WHERE id = ? AND user_id = ?', [body.title || null, body.id, uid]);
      return sendJson(res, 200, { success: true });
    }
    if (p === '/reminders/toggle_reminder.php') {
      const r = await query("UPDATE reminders SET status = IF(status='Completed','Pending','Completed') WHERE id = ? AND user_id = ?", [body.id, uid]);
      if (!r || r.affectedRows === 0) return sendJson(res, 404, { success: false, message: 'Reminder not found' });
      return sendJson(res, 200, { success: true });
    }
    if (p === '/reminders/acknowledge_reminder.php') {
      return sendJson(res, 200, { success: true });
    }
    if (p === '/reminders/delete_reminder.php') {
      await query('DELETE FROM reminders WHERE id = ? AND user_id = ?', [body.id, uid]);
      return sendJson(res, 200, { success: true });
    }

    if (p === '/schedule/get_schedule.php') {
      const rows = await query('SELECT id, title, routine_time AS time, status FROM daily_routines WHERE user_id = ? ORDER BY id ASC', [uid]);
      return sendJson(res, 200, { success: true, items: rows.map((r) => ({ ...r, id: String(r.id) })) });
    }
    if (p === '/schedule/add_item.php') {
      if (!body.title) return sendJson(res, 400, { success: false, message: 'Title is required' });
      const r = await query("INSERT INTO daily_routines (user_id, title, routine_date, routine_time, status) VALUES (?, ?, CURDATE(), ?, 'Pending')", [uid, body.title, toSqlTime(body.time)]);
      return sendJson(res, 201, { success: true, id: String(r.insertId) });
    }
    if (p === '/schedule/toggle_item.php') {
      await query("UPDATE daily_routines SET status = IF(status='Completed','Pending','Completed') WHERE id = ? AND user_id = ?", [body.id, uid]);
      return sendJson(res, 200, { success: true });
    }
    if (p === '/schedule/delete_item.php') {
      await query('DELETE FROM daily_routines WHERE id = ? AND user_id = ?', [body.id, uid]);
      return sendJson(res, 200, { success: true });
    }

    if (p === '/memories/get_memories.php') {
      const rows = await query('SELECT id, title, description, memory_date AS date, subtitle FROM memories WHERE user_id = ? ORDER BY id DESC', [uid]);
      return sendJson(res, 200, { success: true, memories: rows.map((r) => ({ ...r, id: String(r.id) })) });
    }
    if (p === '/memories/get_memory_details.php') {
      const id = url.searchParams.get('id');
      const rows = await query('SELECT id, title, description, memory_date AS date, subtitle FROM memories WHERE id = ? AND user_id = ? LIMIT 1', [id, uid]);
      return rows.length ? sendJson(res, 200, { success: true, memory: rows[0] }) : sendJson(res, 404, { success: false, message: 'Not found' });
    }
    if (p === '/memories/add_memory.php') {
      if (!body.title) return sendJson(res, 400, { success: false, message: 'Title required' });
      const r = await query('INSERT INTO memories (user_id, created_by, title, description, memory_date, subtitle) VALUES (?, ?, ?, ?, CURDATE(), ?)', [uid, user.id, body.title, body.description || '', body.category || 'Family']);
      return sendJson(res, 201, { success: true, id: String(r.insertId) });
    }
    if (p === '/memories/delete_memory.php') {
      await query('DELETE FROM memories WHERE id = ? AND user_id = ?', [body.id, uid]);
      return sendJson(res, 200, { success: true });
    }

    if (p === '/importantpeople/get_people.php') {
      const rows = await query('SELECT id, name, relationship, notes FROM family_members WHERE user_id = ? ORDER BY id ASC', [uid]);
      return sendJson(res, 200, { success: true, people: rows.map((r) => ({ ...r, id: String(r.id) })) });
    }
    if (p === '/importantpeople/add_person.php') {
      if (!body.name) return sendJson(res, 400, { success: false, message: 'Name required' });
      const r = await query('INSERT INTO family_members (user_id, name, relationship, notes) VALUES (?, ?, ?, ?)', [uid, body.name, body.relationship || 'Family', body.notes || '']);
      return sendJson(res, 201, { success: true, id: String(r.insertId) });
    }
    if (p === '/importantpeople/edit_person.php') {
      await query('UPDATE family_members SET name = COALESCE(?, name) WHERE id = ? AND user_id = ?', [body.name || null, body.id, uid]);
      return sendJson(res, 200, { success: true });
    }
    if (p === '/importantpeople/delete_person.php') {
      await query('DELETE FROM family_members WHERE id = ? AND user_id = ?', [body.id, uid]);
      return sendJson(res, 200, { success: true });
    }

    if (p === '/places/get_places.php') {
      const rows = await query('SELECT id, title, description, address, icon_emoji AS iconEmoji FROM safe_places WHERE user_id = ? ORDER BY id ASC', [uid]);
      return sendJson(res, 200, { success: true, subtitle: 'Places you know, with a little help to get there.', places: rows.map((r) => ({ ...r, id: String(r.id) })) });
    }
    if (p === '/places/add_place.php') {
      const title = String(body.title || body.name || '').trim();
      if (!title) return sendJson(res, 400, { success: false, message: 'Place title is required' });
      const r = await query('INSERT INTO safe_places (user_id, title, description, address, icon_emoji) VALUES (?, ?, ?, ?, ?)', [uid, title, body.description || '', body.address || null, body.iconEmoji || '🏡']);
      return sendJson(res, 201, { success: true, id: String(r.insertId) });
    }
    if (p === '/places/delete_place.php') {
      await query('DELETE FROM safe_places WHERE id = ? AND user_id = ?', [body.id, uid]);
      return sendJson(res, 200, { success: true });
    }

    if (p === '/preferences/get_preferences.php') {
      const rows = await query('SELECT * FROM user_preferences WHERE user_id = ? LIMIT 1', [uid]);
      return sendJson(res, 200, { success: true, preferences: rows[0] || { favorite_music: '', favorite_food: '', hobbies: '' } });
    }
    if (p === '/preferences/save_preferences.php') {
      await query(
        'INSERT INTO user_preferences (user_id, favorite_music, favorite_food, hobbies) VALUES (?, ?, ?, ?) ON DUPLICATE KEY UPDATE favorite_music=VALUES(favorite_music), favorite_food=VALUES(favorite_food), hobbies=VALUES(hobbies)',
        [uid, body.favorite_music || '', body.favorite_food || '', body.hobbies || '']
      ).catch(() => {});
      return sendJson(res, 200, { success: true });
    }

    if (p === '/helpfulinformation/get_info.php') {
      const rows = await query('SELECT * FROM helpful_information WHERE user_id = ? LIMIT 1', [uid]);
      const r = rows[0] || {};
      return sendJson(res, 200, { success: true, info: { pleaseCallMe: r.please_call_me || user.name, caregiverContact: r.caregiver_contact || 'QA Caregiver', phoneNumber: r.phone_number || '', communicationStyle: r.communication_style || 'Calm', importantNotes: r.important_notes || '' } });
    }
    if (p === '/helpfulinformation/save_info.php') {
      return sendJson(res, 200, { success: true });
    }

    if (p === '/dailycheckin/get_today.php') {
      return sendJson(res, 200, { success: true, checkin: { mood: 'Calm', note: 'Feeling good' } });
    }
    if (p === '/dailycheckin/save_checkin.php') {
      await query('INSERT INTO daily_checkins (user_id, mood, note, checkin_date) VALUES (?, ?, ?, CURDATE())', [uid, body.mood || 'Calm', body.note || '']).catch(() => {});
      return sendJson(res, 200, { success: true });
    }

    if (p === '/progress/get_progress.php') {
      const rows = await query('SELECT * FROM game_sessions WHERE user_id = ? ORDER BY id DESC LIMIT 20', [uid]);
      return sendJson(res, 200, { success: true, progress: rows, recentGames: rows });
    }
    if (p === '/progress/save_game_score.php') {
      await query('INSERT INTO game_sessions (user_id, game_id, game_title, score, level_reached, duration_seconds, played_at) VALUES (?, ?, ?, ?, ?, ?, NOW())', [uid, body.game_id || 'match_pictures', body.game_title || 'Match the Pictures', Number(body.score || 0), Number(body.level_reached || 1), Number(body.duration_seconds || 10)]).catch(() => {});
      return sendJson(res, 201, { success: true });
    }

    if (p === '/games/get_games.php') {
      return sendJson(res, 200, {
        success: true,
        games: [
          { id: 'match_pictures', title: 'Match the Pictures' },
          { id: 'remember_objects', title: 'Remember the Objects' },
          { id: 'complete_pattern', title: 'Complete the Pattern' }
        ]
      });
    }

    if (p === '/ai/get_recommendations.php') {
      return sendJson(res, 200, {
        success: true,
        engine: 'python',
        patientId: uid,
        patient_id: uid,
        recommendations: [
          { title: 'Afternoon Routine', description: 'Check your daily reminders and enjoy a calm walk.', category: 'routine' }
        ]
      });
    }

    if (p === '/companion/chat.php' || p === '/aiconversations/get_conversations.php') {
      return sendJson(res, 200, { success: true, reply: 'I am here with you. Take a calm breath.', conversations: [] });
    }
    if (p === '/profile/profile_fetch.php') {
      return sendJson(res, 200, { success: true, user });
    }
    if (p === '/profile/profile_edit.php') {
      if (body.name) await query('UPDATE users SET name = ? WHERE id = ?', [body.name, uid]);
      return sendJson(res, 200, { success: true });
    }
    if (p === '/support/get_support.php') {
      return sendJson(res, 200, { success: true, emergencyNumber: '112', caregiverName: 'QA Caregiver' });
    }
    if (p === '/notifications/get_notifications.php' || p === '/notifications/get_due_alarms.php') {
      return sendJson(res, 200, { success: true, notifications: [], alarms: [] });
    }
    if (p === '/notifications/mark_read.php' || p === '/notifications/delete_notification.php') {
      return sendJson(res, 200, { success: true });
    }
    if (p === '/family/get_connections.php' || p === '/familyupdates/get_updates.php' || p === '/album/get_photos.php' || p === '/voice/get_voice_memories.php' || p === '/media/get_media.php') {
      return sendJson(res, 200, { success: true, items: [], connections: [], updates: [], photos: [], voiceMemories: [], media: [] });
    }
    if (p === '/privacy/get_settings.php') {
      return sendJson(res, 200, { success: true, settings: { shareWithCaregiver: true } });
    }
    if (p === '/media/upload.php') {
      return sendJson(res, 400, { success: false, message: 'No media file uploaded' });
    }
    if (p === '/caregiver/get_medications.php' || p === '/caregiver/get_appointments.php') {
      return sendJson(res, 200, { success: true, medications: [], appointments: [] });
    }
    if (p === '/caregiver/add_medication.php') {
      if (user.role !== 'caregiver') return sendJson(res, 403, { success: false, message: 'Caregiver access required' });
      return sendJson(res, 201, { success: true });
    }
    if (p === '/caregiver/get_overview.php' || p === '/caregiver/request_link.php') {
      if (user.role !== 'caregiver') return sendJson(res, 403, { success: false, message: 'Caregiver access required' });
      return sendJson(res, 200, { success: true, medications: [], appointments: [], patients: [] });
    }

    return sendJson(res, 404, { success: false, message: `Unknown endpoint ${p}` });
  } catch (err) {
    return sendJson(res, 500, { success: false, message: 'Internal test server error' });
  }
});

server.listen(PORT, '127.0.0.1', () => {
  console.log(`MindBridge CI test backend listening on http://127.0.0.1:${PORT}`);
});

process.on('SIGTERM', async () => {
  await closePool();
  server.close(() => process.exit(0));
});
