const fs = require('fs');
const path = require('path');

function sanitizePayload(obj) {
  const raw = typeof obj === 'string' ? obj : JSON.stringify(obj, null, 2);
  return raw
    .replace(/(Bearer\s+)[A-Za-z0-9._-]+/gi, '$1[MASKED_TOKEN]')
    .replace(/("password"\s*:\s*)"[^"]*"/gi, '$1"[MASKED]"')
    .replace(/("token"\s*:\s*)"[^"]*"/gi, '$1"[MASKED_TOKEN]"');
}

function saveSanitizedJson(subdir, filename, data) {
  const dir = path.resolve(__dirname, '../reports', subdir);
  fs.mkdirSync(dir, { recursive: true });
  const outPath = path.join(dir, filename);
  fs.writeFileSync(outPath, sanitizePayload(data), 'utf-8');
  return `reports/${subdir}/${filename}`;
}

module.exports = { sanitizePayload, saveSanitizedJson };
