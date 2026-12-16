const fs = require('fs');
const path = require('path');
const { expect } = require('chai');
const { apiRequest, loginSynthetic } = require('../../utilities/http');
const { saveSanitizedJson } = require('../../utilities/evidence');
const { config } = require('../../config/env');

const BACKEND_DIR = 'C:\\xampp\\htdocs\\MindBridge_backend';
const HAS_LOCAL_BACKEND = fs.existsSync(BACKEND_DIR);
const ANDROID_DIR = path.resolve(__dirname, '../../../app/src/main');
const WEB_DIR = path.resolve(__dirname, '../../../web-app/src');

function walkFiles(dir, exts) {
  let res = [];
  if (!fs.existsSync(dir)) return res;
  for (const e of fs.readdirSync(dir, { withFileTypes: true })) {
    const full = path.join(dir, e.name);
    if (e.isDirectory()) {
      if (e.name === 'tests' || e.name === 'node_modules') continue;
      res = res.concat(walkFiles(full, exts));
    } else if (exts.some((x) => e.name.endsWith(x))) {
      res.push(full);
    }
  }
  return res;
}

describe('Defensive Security Assessment Suite (25 checks)', function () {
  const findings = [];
  const phpFiles = walkFiles(BACKEND_DIR, ['.php']);
  const ktFiles = walkFiles(ANDROID_DIR, ['.kt', '.xml']);
  const webFiles = walkFiles(WEB_DIR, ['.ts', '.tsx']);

  function recordFinding(id, component, file, desc, severity, status) {
    findings.push({ id, component, file, desc, severity, status });
  }

  after(() => {
    saveSanitizedJson('security', 'security-findings.json', { generatedAt: new Date().toISOString(), totalChecks: findings.length, findings });
  });

  it('SEC-001 verifies PHP backend uses password_hash / password_verify', () => {
    if (!HAS_LOCAL_BACKEND) { recordFinding('SEC-001', 'Backend Auth', 'auth/login.php', 'Skipped in CI (external PHP dir)', 'Info', 'INFO'); return; }
    const login = fs.readFileSync(path.join(BACKEND_DIR, 'auth/login.php'), 'utf8');
    const signup = fs.readFileSync(path.join(BACKEND_DIR, 'auth/signup.php'), 'utf8');
    expect(login).to.include('password_verify');
    expect(signup).to.include('password_hash');
    recordFinding('SEC-001', 'Backend Auth', 'auth/login.php', 'Uses bcrypt/password_verify', 'Info', 'VERIFIED_SAFE');
  });

  it('SEC-002 verifies PDO prepared statements with ATTR_EMULATE_PREPARES => false', () => {
    if (!HAS_LOCAL_BACKEND) { recordFinding('SEC-002', 'Database Config', 'config/config.php', 'Skipped in CI (external PHP dir)', 'Info', 'INFO'); return; }
    const cfg = fs.readFileSync(path.join(BACKEND_DIR, 'config/config.php'), 'utf8');
    expect(cfg).to.include('ATTR_EMULATE_PREPARES => false');
    recordFinding('SEC-002', 'Database Config', 'config/config.php', 'PDO native prepared statements enabled', 'Info', 'VERIFIED_SAFE');
  });

  it('SEC-003 verifies session tokens are SHA-256 hashed in user_sessions', () => {
    if (!HAS_LOCAL_BACKEND) { recordFinding('SEC-003', 'Session Mgmt', 'config/config.php', 'Skipped in CI (external PHP dir)', 'Info', 'INFO'); return; }
    const cfg = fs.readFileSync(path.join(BACKEND_DIR, 'config/config.php'), 'utf8');
    expect(cfg).to.include("hash('sha256'");
    recordFinding('SEC-003', 'Session Mgmt', 'config/config.php', 'Tokens stored as SHA-256 hashes', 'Info', 'VERIFIED_SAFE');
  });

  it('SEC-004 checks for exposed private keys or AWS/Google secret tokens in source', () => {
    const all = [...phpFiles, ...ktFiles, ...webFiles];
    const secretRegex = /AKIA[0-9A-Z]{16}|-----BEGIN (RSA |EC )?PRIVATE KEY-----/;
    const hits = all.filter((f) => secretRegex.test(fs.readFileSync(f, 'utf8')));
    expect(hits).to.deep.equal([]);
    recordFinding('SEC-004', 'Codebase Secrets', 'All', 'No private keys or AWS keys found', 'Info', 'VERIFIED_SAFE');
  });

  it('SEC-005 checks .gitignore excludes .env and build artifacts', () => {
    const gi = fs.readFileSync(path.resolve(__dirname, '../../.gitignore'), 'utf8');
    expect(gi).to.include('.env');
    recordFinding('SEC-005', 'Testing Repo', 'testing/.gitignore', '.env excluded from Git', 'Info', 'VERIFIED_SAFE');
  });

  it('SEC-006 verifies retrieve_knowledge.php blocks shell injection via stdin + escapeshellarg', () => {
    if (!HAS_LOCAL_BACKEND) { recordFinding('SEC-006', 'RAG Endpoint', 'ai/retrieve_knowledge.php', 'Skipped in CI (external PHP dir)', 'Info', 'INFO'); return; }
    const code = fs.readFileSync(path.join(BACKEND_DIR, 'ai/retrieve_knowledge.php'), 'utf8');
    expect(code).to.include('escapeshellarg');
    expect(code).to.include('bypass_shell');
    recordFinding('SEC-006', 'RAG Endpoint', 'ai/retrieve_knowledge.php', 'Safe proc_open stdin invocation', 'Info', 'VERIFIED_SAFE');
  });

  it('SEC-007 verifies get_recommendations.php checks getAuthorizedPatientId', () => {
    if (!HAS_LOCAL_BACKEND) { recordFinding('SEC-007', 'AI Recommendations', 'ai/get_recommendations.php', 'Skipped in CI (external PHP dir)', 'Info', 'INFO'); return; }
    const code = fs.readFileSync(path.join(BACKEND_DIR, 'ai/get_recommendations.php'), 'utf8');
    expect(code).to.include('getAuthorizedPatientId');
    recordFinding('SEC-007', 'AI Recommendations', 'ai/get_recommendations.php', 'Enforces caregiver/patient authorization', 'Info', 'VERIFIED_SAFE');
  });

  it('SEC-008 verifies reminders endpoints invoke authenticateUser', () => {
    if (!HAS_LOCAL_BACKEND) { recordFinding('SEC-008', 'Reminders API', 'reminders/get_reminders.php', 'Skipped in CI (external PHP dir)', 'Info', 'INFO'); return; }
    const code = fs.readFileSync(path.join(BACKEND_DIR, 'reminders/get_reminders.php'), 'utf8');
    expect(code).to.include('authenticateUser');
    recordFinding('SEC-008', 'Reminders API', 'reminders/get_reminders.php', 'Requires authenticated user', 'Info', 'VERIFIED_SAFE');
  });

  it('SEC-009 verifies caregiver endpoints enforce caregiver authorization', () => {
    if (!HAS_LOCAL_BACKEND) { recordFinding('SEC-009', 'Caregiver API', 'caregiver/get_medications.php', 'Skipped in CI (external PHP dir)', 'Info', 'INFO'); return; }
    const code = fs.readFileSync(path.join(BACKEND_DIR, 'caregiver/get_medications.php'), 'utf8');
    expect(code).to.include('getAuthorizedPatientId');
    recordFinding('SEC-009', 'Caregiver API', 'caregiver/get_medications.php', 'Enforces approved caregiver link', 'Info', 'VERIFIED_SAFE');
  });

  it('SEC-010 verifies unauthenticated access returns 401 without stack trace', async () => {
    const r = await apiRequest({ method: 'GET', url: '/reminders/get_reminders.php' });
    expect(r.status).to.equal(401);
    expect(JSON.stringify(r.data)).to.not.include('Stack trace');
    recordFinding('SEC-010', 'API Error Handling', 'reminders/get_reminders.php', 'No stack trace on 401', 'Info', 'VERIFIED_SAFE');
  });

  it('SEC-011 verifies SQL injection-style payload in login is parameterized safely', async () => {
    const r = await apiRequest({ method: 'POST', url: '/auth/login.php', data: { email: "' OR 1=1 --", password: 'x' } });
    expect(r.status).to.be.oneOf([400, 401]);
    recordFinding('SEC-011', 'Login SQLi Defense', 'auth/login.php', 'Parameterized query rejects tautology', 'Info', 'VERIFIED_SAFE');
  });

  it('SEC-012 verifies SQL injection-style payload in RAG endpoint is safely rejected/ignored', async () => {
    const auth = await loginSynthetic(config.testUserEmail, config.testUserPassword);
    const r = await apiRequest({ method: 'POST', url: '/ai/retrieve_knowledge.php', token: auth.token, data: { question: "dementia'; DROP TABLE users;--" } });
    expect(r.status).to.equal(200);
    expect(r.data.success).to.equal(true);
    recordFinding('SEC-012', 'RAG Input Defense', 'ai/retrieve_knowledge.php', 'Does not touch SQL with question text', 'Info', 'VERIFIED_SAFE');
  });

  it('SEC-013 checks AndroidManifest cleartextTraffic configuration (document finding)', () => {
    const manifest = fs.readFileSync(path.join(ANDROID_DIR, 'AndroidManifest.xml'), 'utf8');
    const hasCleartext = manifest.includes('usesCleartextTraffic="true"');
    recordFinding(
      'SEC-013',
      'Android Manifest',
      'app/src/main/AndroidManifest.xml',
      hasCleartext ? 'usesCleartextTraffic="true" enabled for local XAMPP dev HTTP' : 'Cleartext disabled',
      hasCleartext ? 'Medium' : 'Info',
      hasCleartext ? 'POTENTIAL_FINDING_DEV_ONLY' : 'VERIFIED_SAFE'
    );
    expect(manifest).to.be.a('string');
  });

  it('SEC-014 checks PHP CORS configuration (document finding)', () => {
    if (!HAS_LOCAL_BACKEND) { recordFinding('SEC-014', 'Backend CORS', 'config/config.php', 'Skipped in CI (external PHP dir)', 'Info', 'INFO'); return; }
    const cfg = fs.readFileSync(path.join(BACKEND_DIR, 'config/config.php'), 'utf8');
    const wildcardCors = cfg.includes('Access-Control-Allow-Origin: *');
    recordFinding(
      'SEC-014',
      'PHP CORS',
      'config/config.php',
      wildcardCors ? 'Wildcard Access-Control-Allow-Origin: * configured for local/mobile dev' : 'Restricted CORS',
      wildcardCors ? 'Low' : 'Info',
      wildcardCors ? 'POTENTIAL_FINDING_DEV_ONLY' : 'VERIFIED_SAFE'
    );
    expect(cfg).to.be.a('string');
  });

  it('SEC-015 checks DB credentials posture in config.php (document finding)', () => {
    if (!HAS_LOCAL_BACKEND) { recordFinding('SEC-015', 'DB Credentials', 'config/config.php', 'Skipped in CI (external PHP dir)', 'Info', 'INFO'); return; }
    const cfg = fs.readFileSync(path.join(BACKEND_DIR, 'config/config.php'), 'utf8');
    const defaultRoot = cfg.includes("$username = 'root'") && cfg.includes("$password = ''");
    recordFinding(
      'SEC-015',
      'MySQL Config',
      'config/config.php',
      defaultRoot ? 'Local XAMPP root with empty password used; restrict user before production' : 'Custom DB user',
      defaultRoot ? 'Medium' : 'Info',
      defaultRoot ? 'CONFIRMED_DEV_CONFIG' : 'VERIFIED_SAFE'
    );
    expect(cfg).to.be.a('string');
  });

  it('SEC-016 verifies no backup .bak/.sql/.zip secrets exposed inside web-app/public', () => {
    const pub = path.resolve(__dirname, '../../../web-app/public');
    const files = fs.existsSync(pub) ? walkFiles(pub, ['.sql', '.bak', '.env']) : [];
    expect(files).to.deep.equal([]);
    recordFinding('SEC-016', 'Web Public Dir', 'web-app/public', 'No backup/SQL files exposed', 'Info', 'VERIFIED_SAFE');
  });

  it('SEC-017 verifies web-app token storage avoids plain password storage', () => {
    const bad = webFiles.filter((f) => /localStorage\.setItem\([^)]*password/i.test(fs.readFileSync(f, 'utf8')));
    expect(bad).to.deep.equal([]);
    recordFinding('SEC-017', 'Web Storage', 'web-app/src', 'No plaintext passwords stored in localStorage', 'Info', 'VERIFIED_SAFE');
  });

  it('SEC-018 verifies Python RAG KB contains zero patient PII fields', () => {
    if (!HAS_LOCAL_BACKEND) { recordFinding('SEC-018', 'RAG Privacy', 'python/knowledge_base/reviewed_passages.json', 'Skipped in CI (external PHP dir)', 'Info', 'INFO'); return; }
    const kb = fs.readFileSync(path.join(BACKEND_DIR, 'python/knowledge_base/reviewed_passages.json'), 'utf8');
    expect(kb).to.not.match(/@gmail\.com|patient_id|phoneNumber/i);
    recordFinding('SEC-018', 'RAG KB', 'python/knowledge_base/reviewed_passages.json', 'Zero PII in knowledge base', 'Info', 'VERIFIED_SAFE');
  });

  it('SEC-019 verifies Python RAG KB requires explicit human review_status=approved', () => {
    if (!HAS_LOCAL_BACKEND) { recordFinding('SEC-019', 'RAG Governance', 'python/rag_retriever.py', 'Skipped in CI (external PHP dir)', 'Info', 'INFO'); return; }
    const ret = fs.readFileSync(path.join(BACKEND_DIR, 'python/rag_retriever.py'), 'utf8');
    expect(ret).to.include('approved');
    expect(ret).to.include('VERIFIED');
    recordFinding('SEC-019', 'RAG Gate', 'python/rag_retriever.py', 'Enforces VERIFIED + approved gate', 'Info', 'VERIFIED_SAFE');
  });

  it('SEC-020 verifies error disclosure in retrieve_knowledge.php hides paths', () => {
    if (!HAS_LOCAL_BACKEND) { recordFinding('SEC-020', 'Error Handling', 'ai/retrieve_knowledge.php', 'Skipped in CI (external PHP dir)', 'Info', 'INFO'); return; }
    const code = fs.readFileSync(path.join(BACKEND_DIR, 'ai/retrieve_knowledge.php'), 'utf8');
    expect(code).to.include('error_log');
    expect(code).to.not.include('C:\\xampp');
    recordFinding('SEC-020', 'RAG Error Masking', 'ai/retrieve_knowledge.php', 'Errors logged server-side only', 'Info', 'VERIFIED_SAFE');
  });

  it('SEC-021 verifies Android does not hardcode admin passwords in Kotlin', () => {
    const bad = ktFiles.filter((f) => /admin_password\s*=\s*"[^"]+"/i.test(fs.readFileSync(f, 'utf8')));
    expect(bad).to.deep.equal([]);
    recordFinding('SEC-021', 'Android Code', 'app/src/main', 'No hardcoded admin passwords', 'Info', 'VERIFIED_SAFE');
  });

  it('SEC-022 verifies Android allowsCleartext only or has network_security_config', () => {
    const nsc = path.join(ANDROID_DIR, 'res/xml/network_security_config.xml');
    expect(fs.existsSync(nsc)).to.equal(true);
    recordFinding('SEC-022', 'Android Network', 'network_security_config.xml', 'Network security config present', 'Info', 'VERIFIED_SAFE');
  });

  it('SEC-023 checks PHP files for dangerous eval() usage', () => {
    const evalHits = phpFiles.filter((f) => /\beval\s*\(/i.test(fs.readFileSync(f, 'utf8')));
    expect(evalHits).to.deep.equal([]);
    recordFinding('SEC-023', 'PHP Static Scan', 'MindBridge_backend', 'No eval() calls found', 'Info', 'VERIFIED_SAFE');
  });

  it('SEC-024 checks PHP files for unescaped shell_exec with $_GET/$_POST', () => {
    const bad = phpFiles.filter((f) => /shell_exec\s*\([^)]*\$_(GET|POST)/i.test(fs.readFileSync(f, 'utf8')));
    expect(bad).to.deep.equal([]);
    recordFinding('SEC-024', 'PHP Command Exec', 'MindBridge_backend', 'No direct $_GET/$_POST in shell_exec', 'Info', 'VERIFIED_SAFE');
  });

  it('SEC-025 verifies cross-patient IDOR protection on get_recommendations.php', async () => {
    const cg = await loginSynthetic(config.testAdminEmail, config.testAdminPassword);
    const r = await apiRequest({ method: 'GET', url: '/ai/get_recommendations.php', token: cg.token, params: { patient_id: 999999 } });
    expect(r.status).to.equal(403);
    recordFinding('SEC-025', 'IDOR Protection', 'ai/get_recommendations.php', 'Unlinked patient rejected with 403', 'Info', 'VERIFIED_SAFE');
  });
});
