const fs = require('fs');
const path = require('path');
const { spawnSync } = require('child_process');

const ROOT = path.resolve(__dirname, '..');
spawnSync('node', ['scripts/generate-excel-report.js'], { cwd: ROOT, stdio: 'inherit' });
spawnSync('node', ['scripts/generate-html-report.js'], { cwd: ROOT, stdio: 'inherit' });

const masterPath = path.join(ROOT, 'reports/json/master-results.json');
const master = fs.existsSync(masterPath) ? JSON.parse(fs.readFileSync(masterPath, 'utf8')) : { cases: [] };
const failed = (master.cases || []).filter((c) => c.status === 'FAILED');
const blocked = (master.cases || []).filter((c) => c.status === 'BLOCKED');

const defectMd = [
  '# MindBridge Defect Report',
  '',
  `Generated: ${new Date().toISOString()}`,
  `Total Failed Tests: ${failed.length}`,
  `Total Blocked Tests: ${blocked.length}`,
  '',
  '## Open Defects (From Failed Automated Tests)',
  failed.length === 0
    ? '_No failed test cases recorded in this run._'
    : failed
        .map(
          (f) =>
            `- **DEF-${f.id}** (${f.module} | ${f.platform}): ${f.scenario}\n  - **Actual**: ${f.actual}`
        )
        .join('\n'),
  '',
  '## Blocked Tests',
  blocked.length === 0
    ? '_No blocked test cases._'
    : `- **${blocked.length} Android Appium tests blocked**: ${blocked[0].actual}`
].join('\n');

fs.mkdirSync(path.join(ROOT, 'documentation'), { recursive: true });
fs.writeFileSync(path.join(ROOT, 'documentation/DEFECT_REPORT.md'), defectMd, 'utf8');
console.log('Generated documentation/DEFECT_REPORT.md');
