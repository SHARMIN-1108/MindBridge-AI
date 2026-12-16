const fs = require('fs');
const path = require('path');

const TESTS_DIR = path.resolve(__dirname, '../tests');
const REQUIRED_MINIMUMS = {
  WEB: 80,
  AND: 80,
  API: 70,
  DB: 25,
  INT: 30,
  VAL: 30,
  AUTH: 20,
  SEC: 25,
  PERF: 15,
  ACC: 15,
  REL: 10
};

function walk(dir) {
  let files = [];
  if (!fs.existsSync(dir)) return files;
  for (const entry of fs.readdirSync(dir, { withFileTypes: true })) {
    const full = path.join(dir, entry.name);
    if (entry.isDirectory()) files = files.concat(walk(full));
    else if (entry.name.endsWith('.test.js')) files.push(full);
  }
  return files;
}

const files = walk(TESTS_DIR);
const ids = new Map();
const duplicates = [];

const idRegex = /\b(WEB|AND|API|DB|INT|VAL|AUTH|SEC|PERF|ACC|REL|AI)-(\d{3})\b/g;

for (const file of files) {
  const text = fs.readFileSync(file, 'utf8');
  // Match literal it('ID-NNN ...') or array-driven ['ID-NNN', ...] test definitions
  const defRegex = /(?:it\(\s*|\[\s*)['"`]((WEB|AND|API|DB|INT|VAL|AUTH|SEC|PERF|ACC|REL|AI)-\d{3})\b/g;
  let m;
  while ((m = defRegex.exec(text)) !== null) {
    const id = m[1];
    if (ids.has(id)) duplicates.push({ id, first: ids.get(id), second: file });
    else ids.set(id, file);
  }
}

const counts = {};
for (const prefix of ['WEB', 'AND', 'API', 'DB', 'INT', 'VAL', 'AUTH', 'SEC', 'PERF', 'ACC', 'REL', 'AI']) {
  counts[prefix] = 0;
}
for (const id of ids.keys()) {
  const prefix = id.split('-')[0];
  counts[prefix] = (counts[prefix] || 0) + 1;
}

console.log('Unique Test ID Counts by Prefix:');
console.table(counts);
console.log(`Total Unique Test Cases: ${ids.size}`);

let failed = false;
if (duplicates.length > 0) {
  console.error('Duplicate test IDs found:', duplicates);
  failed = true;
}
for (const [prefix, min] of Object.entries(REQUIRED_MINIMUMS)) {
  if ((counts[prefix] || 0) < min) {
    console.error(`Coverage shortfall for ${prefix}: ${counts[prefix] || 0} < ${min}`);
    failed = true;
  }
}
if (ids.size < 400) {
  console.error(`Total unique test count ${ids.size} is below required 400.`);
  failed = true;
}

if (failed) process.exit(1);
console.log('VERIFIED: All minimum category counts and >=400 total unique test IDs satisfied.');
