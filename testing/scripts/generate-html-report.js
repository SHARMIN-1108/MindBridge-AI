const fs = require('fs');
const path = require('path');

const ROOT = path.resolve(__dirname, '..');
const MASTER_JSON = path.join(ROOT, 'reports/json/master-results.json');
const OUT_HTML = path.join(ROOT, 'reports/html/index.html');

function esc(s) {
  return String(s || '')
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;');
}

function main() {
  fs.mkdirSync(path.dirname(OUT_HTML), { recursive: true });
  const master = fs.existsSync(MASTER_JSON)
    ? JSON.parse(fs.readFileSync(MASTER_JSON, 'utf8'))
    : { projectName: 'MindBridge', generatedAt: new Date().toISOString(), suites: [], cases: [] };

  const cases = master.cases || [];
  const passed = cases.filter((c) => c.status === 'PASSED').length;
  const failed = cases.filter((c) => c.status === 'FAILED').length;
  const blocked = cases.filter((c) => c.status === 'BLOCKED').length;
  const skipped = cases.filter((c) => c.status === 'SKIPPED').length;

  const rowsHtml = cases
    .map(
      (c) =>
        `<tr class="${c.status.toLowerCase()}"><td>${c.serial}</td><td>${esc(c.id)}</td><td>${esc(c.module)}</td><td>${esc(c.scenario)}</td><td><b>${esc(c.status)}</b></td><td>${c.durationMs} ms</td><td>${esc(c.actual)}</td></tr>`
    )
    .join('\n');

  const html = `<!doctype html>
<html lang="en">
<head>
<meta charset="utf-8"/>
<title>MindBridge Master Test Report</title>
<style>
body{font-family:Segoe UI,Arial,sans-serif;background:#0b1528;color:#eef4ff;margin:24px}
.cards{display:flex;gap:14px;flex-wrap:wrap;margin-bottom:20px}
.card{background:#122240;border:1px solid #2b4578;border-radius:10px;padding:14px 18px;min-width:140px}
table{width:100%;border-collapse:collapse;background:#101d36;font-size:13px}
th,td{border:1px solid #253b68;padding:8px;text-align:left}
th{background:#182d54;position:sticky;top:0}
tr.passed td:nth-child(5){color:#6ee7b7}
tr.failed td:nth-child(5){color:#fca5a5}
tr.blocked td:nth-child(5){color:#fde047}
</style>
</head>
<body>
<h1>MindBridge Master QA Test Report</h1>
<p>Generated: ${esc(master.generatedAt)}</p>
<div class="cards">
  <div class="card"><div>Total Cases</div><h2>${cases.length}</h2></div>
  <div class="card"><div>Passed</div><h2>${passed}</h2></div>
  <div class="card"><div>Failed</div><h2>${failed}</h2></div>
  <div class="card"><div>Blocked</div><h2>${blocked}</h2></div>
  <div class="card"><div>Skipped</div><h2>${skipped}</h2></div>
</div>
<table>
<thead><tr><th>#</th><th>ID</th><th>Module</th><th>Scenario</th><th>Status</th><th>Duration</th><th>Actual Result</th></tr></thead>
<tbody>${rowsHtml}</tbody>
</table>
</body>
</html>`;

  fs.writeFileSync(OUT_HTML, html, 'utf8');
  console.log(`Generated HTML report: ${OUT_HTML}`);
}

main();
