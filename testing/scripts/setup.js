const fs = require('fs');
const path = require('path');

const dirs = [
  'reports/excel',
  'reports/html',
  'reports/json',
  'reports/junit',
  'reports/screenshots/web',
  'reports/screenshots/android',
  'reports/logs',
  'reports/performance',
  'reports/security'
];

for (const d of dirs) {
  fs.mkdirSync(path.resolve(__dirname, '..', d), { recursive: true });
}
console.log('Initialized testing/ report directories.');
