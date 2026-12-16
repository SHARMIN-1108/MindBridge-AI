const fs = require('fs');
const path = require('path');
const ExcelJS = require('exceljs');

const ROOT = path.resolve(__dirname, '..');
const MASTER_JSON = path.join(ROOT, 'reports/json/master-results.json');
const OUT_XLSX = path.join(ROOT, 'reports/excel/MASTER_SOFTWARE_TEST_REPORT.xlsx');

const STATUS_COLORS = {
  PASSED: 'FFC6EFCE',
  FAILED: 'FFFFC7CE',
  BLOCKED: 'FFFFEB9C',
  SKIPPED: 'FFFCE4D6',
  'NOT EXECUTED': 'FFD9E1F2'
};

const CASE_COLUMNS = [
  { header: 'Serial No', key: 'serial', width: 10 },
  { header: 'Test Case ID', key: 'id', width: 14 },
  { header: 'Module', key: 'module', width: 24 },
  { header: 'Platform', key: 'platform', width: 18 },
  { header: 'Test Category', key: 'category', width: 22 },
  { header: 'Test Scenario', key: 'scenario', width: 42 },
  { header: 'Preconditions', key: 'preconditions', width: 30 },
  { header: 'Test Data', key: 'testData', width: 22 },
  { header: 'Execution Steps', key: 'steps', width: 34 },
  { header: 'Expected Result', key: 'expected', width: 28 },
  { header: 'Actual Result', key: 'actual', width: 32 },
  { header: 'Status', key: 'status', width: 15 },
  { header: 'Priority', key: 'priority', width: 12 },
  { header: 'Severity', key: 'severity', width: 12 },
  { header: 'Duration (ms)', key: 'durationMs', width: 14 },
  { header: 'Executed At', key: 'executedAt', width: 24 },
  { header: 'Evidence Path', key: 'evidencePath', width: 28 },
  { header: 'Defect Ref', key: 'defectRef', width: 15 },
  { header: 'Remarks', key: 'remarks', width: 28 }
];

function styleCaseSheet(ws, rows) {
  ws.columns = CASE_COLUMNS;
  ws.views = [{ state: 'frozen', ySplit: 1 }];
  ws.autoFilter = { from: 'A1', to: 'S1' };
  const hdr = ws.getRow(1);
  hdr.font = { bold: true, color: { argb: 'FFFFFFFF' } };
  hdr.fill = { type: 'pattern', pattern: 'solid', fgColor: { argb: 'FF0F2B5B' } };
  rows.forEach((r) => {
    const row = ws.addRow(r);
    row.alignment = { wrapText: true, vertical: 'top' };
    const statusCell = row.getCell('status');
    const color = STATUS_COLORS[r.status] || STATUS_COLORS['NOT EXECUTED'];
    statusCell.fill = { type: 'pattern', pattern: 'solid', fgColor: { argb: color } };
    statusCell.font = { bold: true };
  });
}

async function main() {
  fs.mkdirSync(path.dirname(OUT_XLSX), { recursive: true });
  const master = fs.existsSync(MASTER_JSON)
    ? JSON.parse(fs.readFileSync(MASTER_JSON, 'utf8'))
    : { projectName: 'MindBridge', generatedAt: new Date().toISOString(), suites: [], cases: [] };
  const cases = master.cases || [];

  const wb = new ExcelJS.Workbook();
  wb.creator = 'MindBridge QA Automation';
  wb.created = new Date();

  // 1. Executive Dashboard
  const dash = wb.addWorksheet('Executive Dashboard');
  dash.columns = [{ width: 34 }, { width: 22 }, { width: 24 }];
  dash.addRow(['MindBridge Master Software Test Dashboard', '', '']).font = { bold: true, size: 15 };
  dash.addRow(['Generated At', master.generatedAt, '']);
  dash.addRow([]);
  const metrics = [
    ['Total Test Cases', { formula: "COUNTA('Master Test Cases'!B2:B1000)" }],
    ['Passed Tests', { formula: "COUNTIF('Master Test Cases'!L2:L1000,\"PASSED\")" }],
    ['Failed Tests', { formula: "COUNTIF('Master Test Cases'!L2:L1000,\"FAILED\")" }],
    ['Blocked Tests', { formula: "COUNTIF('Master Test Cases'!L2:L1000,\"BLOCKED\")" }],
    ['Skipped Tests', { formula: "COUNTIF('Master Test Cases'!L2:L1000,\"SKIPPED\")" }],
    ['Total Executed (Passed + Failed)', { formula: 'B5+B6' }],
    ['Pass Percentage (Executed)', { formula: 'IF(B9=0,0,ROUND((B5/B9)*100,2))' }],
    ['Failure Percentage (Executed)', { formula: 'IF(B9=0,0,ROUND((B6/B9)*100,2))' }],
    ['Execution Coverage (%)', { formula: 'IF(B4=0,0,ROUND((B9/B4)*100,2))' }],
    ['Average Execution Time (ms)', { formula: "IF(B4=0,0,ROUND(AVERAGE('Master Test Cases'!O2:O1000),2))" }]
  ];
  for (const [k, v] of metrics) {
    const row = dash.addRow([k, v]);
    row.getCell(1).font = { bold: true };
  }

  // 2. Project Information
  const info = wb.addWorksheet('Project Information');
  info.columns = [{ width: 30 }, { width: 65 }];
  info.addRows([
    ['Project Name', 'MindBridge — Alzheimer Support Companion (Android + Web + PHP + MySQL + Python AI/RAG)'],
    ['Android Package', 'com.example.mindbridge'],
    ['Web Stack', 'React 18 + TypeScript + Vite 6 + Tailwind CSS'],
    ['Backend Stack', 'PHP 8 (XAMPP) + MySQL (mindbridge_test) + Python 3.12 (TF-IDF RAG & Recommendations)'],
    ['On-Device AI', 'Qwen2.5-1.5B (LiteRT-LM CPU) + TFLite Emotion Classifier (dair-ai/emotion)'],
    ['Test Framework', 'Node.js + Mocha + Chai + Selenium WebDriver + Appium + Axios + MySQL2 + Autocannon + Axe-core + ExcelJS']
  ]);

  // 3. Master Test Cases
  styleCaseSheet(wb.addWorksheet('Master Test Cases'), cases);

  // 4..15 Module Worksheets
  const sheetMappings = [
    ['Web Testing', (c) => c.id.startsWith('WEB-')],
    ['Android Testing', (c) => c.id.startsWith('AND-')],
    ['API Testing', (c) => c.id.startsWith('API-')],
    ['Database Testing', (c) => c.id.startsWith('DB-')],
    ['Integration Testing', (c) => c.id.startsWith('INT-')],
    ['Validation Testing', (c) => c.id.startsWith('VAL-')],
    ['Authentication Testing', (c) => c.id.startsWith('AUTH-')],
    ['Security Assessment', (c) => c.id.startsWith('SEC-')],
    ['Performance Testing', (c) => c.id.startsWith('PERF-')],
    ['Accessibility Testing', (c) => c.id.startsWith('ACC-')],
    ['Reliability Testing', (c) => c.id.startsWith('REL-')],
    ['AI Testing', (c) => c.id.startsWith('AI-')]
  ];
  for (const [sheetName, pred] of sheetMappings) {
    styleCaseSheet(wb.addWorksheet(sheetName), cases.filter(pred));
  }

  // 16. Failed Test Cases
  const failedCases = cases.filter((c) => c.status === 'FAILED');
  styleCaseSheet(wb.addWorksheet('Failed Test Cases'), failedCases);

  // 17. Blocked Test Cases
  const blockedCases = cases.filter((c) => c.status === 'BLOCKED');
  styleCaseSheet(wb.addWorksheet('Blocked Test Cases'), blockedCases);

  // 18. Defect Register
  const defWs = wb.addWorksheet('Defect Register');
  defWs.columns = [
    { header: 'Defect ID', key: 'defectId', width: 16 },
    { header: 'Test Case ID', key: 'testId', width: 14 },
    { header: 'Module', key: 'module', width: 22 },
    { header: 'Platform', key: 'platform', width: 16 },
    { header: 'Severity', key: 'severity', width: 12 },
    { header: 'Actual Behavior', key: 'actual', width: 48 },
    { header: 'Status', key: 'status', width: 14 }
  ];
  failedCases.forEach((c) => {
    defWs.addRow({
      defectId: `DEF-${c.id}`,
      testId: c.id,
      module: c.module,
      platform: c.platform,
      severity: c.severity,
      actual: c.actual,
      status: 'Open'
    });
  });

  // 19. Requirements Traceability
  const reqWs = wb.addWorksheet('Requirements Traceability');
  reqWs.columns = [
    { header: 'Requirement Area', key: 'area', width: 28 },
    { header: 'Test Prefix', key: 'prefix', width: 14 },
    { header: 'Planned Min', key: 'min', width: 14 },
    { header: 'Implemented', key: 'impl', width: 14 }
  ];
  for (const [name, pred] of sheetMappings) {
    const matched = cases.filter(pred);
    reqWs.addRow({
      area: name,
      prefix: matched[0] ? matched[0].id.split('-')[0] : '-',
      min: '-',
      impl: matched.length
    });
  }

  // 20. Execution History
  const histWs = wb.addWorksheet('Execution History');
  histWs.columns = [
    { header: 'Run Timestamp', key: 'ts', width: 26 },
    { header: 'Total Cases', key: 'total', width: 14 },
    { header: 'Passed', key: 'passed', width: 12 },
    { header: 'Failed', key: 'failed', width: 12 },
    { header: 'Blocked', key: 'blocked', width: 12 }
  ];
  histWs.addRow({
    ts: master.generatedAt,
    total: cases.length,
    passed: cases.filter((c) => c.status === 'PASSED').length,
    failed: failedCases.length,
    blocked: blockedCases.length
  });

  // 21. Final Quality Summary
  const sumWs = wb.addWorksheet('Final Quality Summary');
  sumWs.columns = [{ width: 32 }, { width: 45 }];
  const passedCount = cases.filter((c) => c.status === 'PASSED').length;
  const executedCount = passedCount + failedCases.length;
  const passPct = executedCount ? ((passedCount / executedCount) * 100).toFixed(2) : '0.00';
  sumWs.addRows([
    ['Total Unique Test Cases', cases.length],
    ['Executed (Passed + Failed)', executedCount],
    ['Passed', passedCount],
    ['Failed', failedCases.length],
    ['Blocked', blockedCases.length],
    ['Pass Rate (Executed)', `${passPct}%`],
    ['Quality Target (>= 95% Executed Pass Rate & 0 Critical Failures)', Number(passPct) >= 95 && failedCases.length === 0 ? 'MEETS TARGET' : 'REQUIRES ATTENTION']
  ]);

  await wb.xlsx.writeFile(OUT_XLSX);
  console.log(`Generated Excel report (21 worksheets): ${OUT_XLSX}`);
}

main().catch((e) => {
  console.error(e);
  process.exit(1);
});
