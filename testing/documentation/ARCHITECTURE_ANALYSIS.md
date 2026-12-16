# MindBridge — Architecture Analysis

## End-to-End Data Flow
1. **Android (`RetrofitClient` / `ApiClient`)** and **Web (`web-app/src/services/apiClient.ts` via Vite `/api` proxy)** both call `http://localhost/MindBridge_backend/*` with `Authorization: Bearer <token>`.
2. **PHP Backend (`config/config.php`)** authenticates via `authenticateUser($pdo, false)` against `user_sessions` and enforces role/ownership via `getAuthorizedPatientId($pdo, $user, $patientId)`.
3. **Database (`MySQL`)** persists all 22 domain tables via native PDO prepared statements (`ATTR_EMULATE_PREPARES => false`).
4. **Python Bridge (`proc_open`)** runs `ai_recommendations.py` and `rag_retriever.py` using `stdin`/`stdout` JSON with `bypass_shell => true` and zero shell interpolation.
5. **On-Device Android AI** executes `OnDeviceEmotionTfliteClassifier` (<5 ms) and `OnDeviceLlmService` (`Qwen2.5-1.5B` LiteRT-LM CPU) locally on the phone.
