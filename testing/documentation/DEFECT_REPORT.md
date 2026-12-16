# MindBridge Defect Report

Generated: 2026-12-16T04:11:02.783Z
Total Failed Tests: 7
Total Blocked Tests: 0

## Open Defects (From Failed Automated Tests)
- **DEF-DB-022** (Database Testing | Backend/FullStack): DB-022 verifies family_members and safe_places schemas
  - **Actual**: expected [ 'id', 'user_id', 'title', …(4) ] to be a superset of [ 'id', 'user_id', 'name', 'address' ]
- **DEF-API-006** (API Testing | Backend/FullStack): API-006 GET dashboard/summary.php returns patient dashboard JSON
  - **Actual**: expected '<br />\n<b>Fatal error</b>:  Uncaught…' to be an object
- **DEF-API-063** (API Testing | Backend/FullStack): API-063 GET ai/get_recommendations.php uses python engine for patient
  - **Actual**: expected 'php-fallback' to equal 'python'
- **DEF-AI-001** (AI Testing | Backend/FullStack): AI-001 ai/get_recommendations.php returns python engine output
  - **Actual**: expected 'php-fallback' to equal 'python'
- **DEF-WEB-065** (Web Testing | Web): WEB-065 Sidebar navigation links contain zero broken internal paths on /home
  - **Actual**: expected +0 to be above 3
- **DEF-INT-007** (Integration Testing | Backend/FullStack): INT-007 safe place created via API appears on Web SafePlacesPage
  - **Actual**: Wait timed out after 10014ms
- **DEF-INT-027** (Integration Testing | Backend/FullStack): INT-027 Python AI recommendations endpoint aligns with Android CompanionViewModel
  - **Actual**: expected 'php-fallback' to equal 'python'

## Blocked Tests
_No blocked test cases._