# MindBridge — Project Analysis (Phase 1)

## 1. Workspace Structure
- **Android App**: `c:\Users\SCAD LAB\AndroidStudioProjects\mindbridge\app\` (`com.example.mindbridge`, Kotlin, Jetpack Compose, `minSdk 24`, `targetSdk 37`, `MainActivity`).
- **Web App**: `c:\Users\SCAD LAB\AndroidStudioProjects\mindbridge\web-app\` (React 18, TypeScript, Vite 6, Tailwind CSS v4, React Router 7, Axios).
- **Backend API**: `C:\xampp\htdocs\MindBridge_backend\` (PHP 8 + PDO MySQL + Python 3.12 via `proc_open`).
- **Database**: MySQL `mindbridge` (22 tables); isolated QA clone `mindbridge_test`.
- **Testing Framework**: `c:\Users\SCAD LAB\AndroidStudioProjects\mindbridge\testing\` (Node.js QA automation).

## 2. User Roles & Authentication
- **Patient**: Accesses dashboard, reminders, schedule, daily check-ins, AI Companion (local Qwen2.5-1.5B + TFLite emotion classifier + RAG), memories, album, voice memories, important people, safe places, Things I Like preferences, 3 Brain Games, progress, notifications, support.
- **Caregiver**: Accesses caregiver overview, linked patients, medications, appointments, family updates, and shared patient care views (`getAuthorizedPatientId` enforces `Approved` link in `caregiver_patient`).
- **Auth**: `Bearer` tokens stored as SHA-256 hashes in `user_sessions` (`expires_at`, `revoked_at`). Android stores multi-account credentials via `EncryptedSharedPreferences` / Android Keystore.

## 3. AI, SLM, TFLite & RAG Features
- **On-Device SLM**: `Qwen2.5-1.5B-Instruct` via LiteRT-LM (`Backend.CPU()`, `OnDeviceLlmService.kt`).
- **On-Device Emotion Classifier**: `mindbridge_emotion.tflite` (`dair-ai/emotion`, 85.00% test accuracy, `OnDeviceEmotionTfliteClassifier.kt`).
- **Python AI Recommendations**: `python/ai_recommendations.py` invoked via `ai/get_recommendations.php`.
- **Python TF-IDF RAG**: `python/rag_retriever.py` + `knowledge_base/reviewed_passages.json` invoked via `ai/retrieve_knowledge.php`, gated by `verification_status == "VERIFIED"` and `review_status == "approved"`.
