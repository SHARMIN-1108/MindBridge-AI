# MindBridge — Master Test Plan & Requirements Traceability

## Test Distribution (415 Unique Cases + 4 Smoke = 419 Total)
| Category | Prefix | Minimum | Implemented | Tooling |
|---|---|---:|---:|---|
| Web Functional | `WEB-` | 80 | 80 | Selenium WebDriver (Edge) + Mocha |
| Android Functional | `AND-` | 80 | 80 | Appium 2 + UiAutomator2 + WebdriverIO |
| Backend API | `API-` | 70 | 70 | Axios + Mocha + Chai |
| Database | `DB-` | 25 | 25 | MySQL2 (`mindbridge_test`) |
| Integration | `INT-` | 30 | 30 | Selenium + Axios + Contract Checks |
| Validation & Boundary | `VAL-` | 30 | 30 | Axios + Boundary/Unicode/Tamil |
| Auth & Authorization | `AUTH-` | 20 | 20 | Axios + Static Keystore Checks |
| Defensive Security | `SEC-` | 25 | 25 | Static Scan + Config + IDOR + SQLi |
| Performance & Load | `PERF-` | 15 | 15 | Autocannon (Bounded Local) |
| Responsive & A11y | `ACC-` | 15 | 15 | Selenium + `@axe-core/webdriverjs` |
| Reliability & Recovery | `REL-` | 10 | 10 | Axios + Selenium + Offline Queue |
| AI / SLM / RAG | `AI-` | - | 15 | Python unittest + PHP RAG + TFLite |

## Quality Gates
- Minimum 400 unique test cases (`415` verified via `npm run verify:coverage`).
- Zero production customer data used (`mindbridge_test` + `@mindbridge.test`).
- Target `>= 95%` pass rate on executed tests, 0 unresolved critical defects.
