const fs = require('fs');
const path = require('path');
const { spawnSync } = require('child_process');

const ROOT = path.resolve(__dirname, '..');
const JSON_DIR = path.join(ROOT, 'reports/json');
const JUNIT_DIR = path.join(ROOT, 'reports/junit');
fs.mkdirSync(JSON_DIR, { recursive: true });
fs.mkdirSync(JUNIT_DIR, { recursive: true });

const SUITES = [
  { key: 'smoke', label: 'Smoke', dir: 'tests/smoke' },
  { key: 'database', label: 'Database Testing', dir: 'tests/database' },
  { key: 'api', label: 'API Testing', dir: 'tests/api' },
  { key: 'authentication', label: 'Authentication Testing', dir: 'tests/authentication' },
  { key: 'validation', label: 'Validation Testing', dir: 'tests/validation' },
  { key: 'security', label: 'Security Assessment', dir: 'tests/security' },
  { key: 'ai', label: 'AI Testing', dir: 'tests/ai' },
  { key: 'reliability', label: 'Reliability Testing', dir: 'tests/reliability' },
  { key: 'performance', label: 'Performance Testing', dir: 'tests/performance' },
  { key: 'web', label: 'Web Testing', dir: 'tests/web' },
  { key: 'accessibility', label: 'Accessibility Testing', dir: 'tests/accessibility' },
  { key: 'integration', label: 'Integration Testing', dir: 'tests/integration' },
  { key: 'android', label: 'Android Testing', dir: 'tests/android' }
];

const failedOnly = process.argv.includes('--failed-only');
const consolidateOnly = process.argv.includes('--consolidate-only');
const suitesArg = process.argv.find((a) => a.startsWith('--suites='));
const selectedKeys = suitesArg
  ? new Set(suitesArg.replace('--suites=', '').split(',').map((s) => s.trim()).filter(Boolean))
  : null;
const activeSuites = selectedKeys ? SUITES.filter((s) => selectedKeys.has(s.key)) : SUITES;
const masterPath = path.join(JSON_DIR, 'master-results.json');
let previousFailedIds = [];
if (failedOnly && fs.existsSync(masterPath)) {
  const prev = JSON.parse(fs.readFileSync(masterPath, 'utf8'));
  previousFailedIds = (prev.cases || []).filter((c) => c.status === 'FAILED').map((c) => c.id);
}

const allCases = [];
const suiteSummaries = [];
let anyFailure = false;

for (const s of activeSuites) {
  if (failedOnly && previousFailedIds.length === 0) continue;
  const relOutJson = `reports/json/suite-${s.key}.json`;
  const outJson = path.join(ROOT, relOutJson);

  if (!consolidateOnly) {
    console.log(`\n=== Running ${s.label} (${s.dir}) ===`);
    const res = spawnSync(
      'npx',
      ['mocha', s.dir, '--reporter', 'json', '--reporter-options', `output=${relOutJson}`].concat(
        failedOnly && previousFailedIds.length > 0 ? ['--grep', previousFailedIds.join('|')] : []
      ),
      { cwd: ROOT, shell: true, encoding: 'utf8' }
    );
    if (res.status !== 0) {
      anyFailure = true;
    }
  }

  let parsed = null;
  if (fs.existsSync(outJson)) {
    try {
      parsed = JSON.parse(fs.readFileSync(outJson, 'utf8'));
    } catch {}
  }

  const androidBlockedPath = path.join(JSON_DIR, 'android-blocked.json');
  const blockedSet = new Set();
  if (s.key === 'android' && fs.existsSync(androidBlockedPath)) {
    try {
      const b = JSON.parse(fs.readFileSync(androidBlockedPath, 'utf8'));
      (b.blockedIds || []).forEach((id) => blockedSet.add(id));
    } catch {}
  }

  const tests = (parsed && parsed.tests) || [];
  const passSet = new Set(((parsed && parsed.passes) || []).map((x) => x.fullTitle));
  const failMap = new Map(((parsed && parsed.failures) || []).map((x) => [x.fullTitle, x]));
  const pendSet = new Set(((parsed && parsed.pending) || []).map((x) => x.fullTitle));

  let passed = 0;
  let failed = 0;
  let blocked = 0;
  let skipped = 0;

  for (const t of tests) {
    const idMatch = t.title.match(/^([A-Z]+-\d{3})\b/);
    const testId = idMatch ? idMatch[1] : `${s.key.toUpperCase()}-000`;
    let status = 'NOT EXECUTED';
    let failureMsg = null;

    if (passSet.has(t.fullTitle)) {
      status = 'PASSED';
      passed++;
    } else if (failMap.has(t.fullTitle)) {
      status = 'FAILED';
      failed++;
      anyFailure = true;
      const f = failMap.get(t.fullTitle);
      failureMsg = f && f.err && f.err.message ? f.err.message : 'Test assertion failed';
    } else if (pendSet.has(t.fullTitle)) {
      if (blockedSet.has(testId)) {
        status = 'BLOCKED';
        blocked++;
      } else {
        status = 'SKIPPED';
        skipped++;
      }
    }

    allCases.push({
      serial: allCases.length + 1,
      id: testId,
      module: s.label,
      platform: s.key === 'android' ? 'Android' : s.key === 'web' || s.key === 'accessibility' ? 'Web' : 'Backend/FullStack',
      category: s.label,
      scenario: t.title,
      preconditions: 'Isolated test DB mindbridge_test + synthetic QA accounts',
      testData: 'Synthetic QA fixtures',
      steps: `Execute ${t.fullTitle}`,
      expected: 'Passes assertions without crash or error',
      actual: failureMsg || (status === 'BLOCKED' ? 'Blocked: Appium/UiAutomator2 session unavailable' : 'Matched expected behavior'),
      status,
      priority: 'High',
      severity: status === 'FAILED' ? 'High' : 'Medium',
      durationMs: t.duration || 0,
      executedAt: new Date().toISOString(),
      evidencePath: s.key === 'web' ? `reports/screenshots/web/${testId}-*.png` : '',
      defectRef: status === 'FAILED' ? `DEF-${testId}` : '',
      remarks: status === 'BLOCKED' ? 'Requires active Appium UiAutomator2 session on device' : ''
    });
  }

  suiteSummaries.push({
    suite: s.key,
    label: s.label,
    total: tests.length,
    passed,
    failed,
    blocked,
    skipped
  });
  console.log(`Result ${s.label}: total=${tests.length}, passed=${passed}, failed=${failed}, blocked=${blocked}, skipped=${skipped}`);
}

const master = {
  projectName: 'MindBridge Alzheimer Support Companion',
  generatedAt: new Date().toISOString(),
  suites: suiteSummaries,
  cases: allCases
};
fs.writeFileSync(masterPath, JSON.stringify(master, null, 2), 'utf8');

// Write consolidated JUnit XML
const totalTests = allCases.length;
const totalFailures = allCases.filter((c) => c.status === 'FAILED').length;
const totalSkipped = allCases.filter((c) => c.status === 'SKIPPED' || c.status === 'BLOCKED').length;
const junitXml = [
  '<?xml version="1.0" encoding="UTF-8"?>',
  `<testsuite name="MindBridge Master Suite" tests="${totalTests}" failures="${totalFailures}" skipped="${totalSkipped}">`,
  ...allCases.map((c) => {
    const safeName = c.scenario.replace(/&/g, '&amp;').replace(/"/g, '&quot;').replace(/</g, '&lt;');
    const sec = ((c.durationMs || 0) / 1000).toFixed(3);
    if (c.status === 'FAILED') {
      const msg = String(c.actual).replace(/&/g, '&amp;').replace(/</g, '&lt;');
      return `  <testcase name="${safeName}" classname="${c.module}" time="${sec}"><failure message="${msg}"/></testcase>`;
    }
    if (c.status === 'BLOCKED' || c.status === 'SKIPPED') {
      return `  <testcase name="${safeName}" classname="${c.module}" time="${sec}"><skipped message="${c.status}"/></testcase>`;
    }
    return `  <testcase name="${safeName}" classname="${c.module}" time="${sec}"/>`;
  }),
  '</testsuite>'
].join('\n');
fs.writeFileSync(path.join(JUNIT_DIR, 'test-results.xml'), junitXml, 'utf8');

// Always generate reports even if some suites failed
spawnSync('node', ['scripts/generate-reports.js'], { cwd: ROOT, stdio: 'inherit' });

process.exit(anyFailure ? 1 : 0);
