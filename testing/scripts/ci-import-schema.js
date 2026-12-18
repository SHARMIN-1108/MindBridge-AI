const fs = require('fs');
const path = require('path');
const mysql = require('mysql2/promise');

async function main() {
  const sqlPath = path.resolve(__dirname, 'ci-schema.sql');
  const sql = fs.readFileSync(sqlPath, 'utf8');
  const conn = await mysql.createConnection({
    host: process.env.TEST_DB_HOST || '127.0.0.1',
    port: Number(process.env.TEST_DB_PORT || 3306),
    user: process.env.TEST_DB_USER || 'root',
    password: process.env.TEST_DB_PASSWORD || '',
    database: process.env.TEST_DB_NAME || 'mindbridge_test',
    multipleStatements: true
  });
  await conn.query(sql);
  await conn.end();
  console.log('Imported ci-schema.sql into', process.env.TEST_DB_NAME || 'mindbridge_test');
}

main().catch((err) => {
  console.error('Schema import failed:', err.message);
  process.exit(1);
});
