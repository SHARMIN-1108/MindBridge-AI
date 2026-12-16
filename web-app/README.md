# MindBridge Web Application

A responsive React + TypeScript web application for **MindBridge**, providing calm daily memory care, routine tracking, AI Companion support, and caregiver coordination—connected directly to the existing MindBridge PHP & MySQL backend alongside the MindBridge Android application.

---

## 1. Project Overview

MindBridge supports two primary user roles sharing one centralized PHP + MySQL backend:

- **Patient**: Manages daily routines, reminders, mood check-ins, memories (stories, photo album, voice memories), important people, safe places, personal preferences, brain games, activity progress, family connections, emergency SOS, and private AI Companion conversations.
- **Caregiver / Family**: Links with approved patient accounts to monitor daily adherence, track medications and doses, review appointments, and view recent care activity.

---

## 2. Technology Stack

- **Frontend Framework**: React 18 (`react`, `react-dom`) + TypeScript 5.7
- **Build Tool**: Vite 6 (`@vitejs/plugin-react`)
- **Styling**: Tailwind CSS v4 (`@tailwindcss/vite`) with MindBridge Teal/Mint theme tokens
- **Routing**: React Router DOM v7 (`react-router-dom`) with `React.lazy` route-based code splitting
- **HTTP Client**: Axios (`axios`) with Bearer token, error normalization, and `401` session-expiry interceptors
- **Icons**: Lucide React (`lucide-react`)
- **Backend (Existing, Unmodified)**: PHP 8+ REST endpoints (`C:\xampp\htdocs\MindBridge_backend`) + MySQL (`mindbridge`)

---

## 3. System Architecture

```text
+-----------------------+        /api/* (Vite Proxy)        +-------------------------------+
|  React Web App        | --------------------------------> |  Apache + PHP Backend         |
|  (web-app, port 5173) |   or VITE_API_BASE_URL in prod    |  (MindBridge_backend)         |
+-----------------------+                                   +---------------+---------------+
                                                                            |
+-----------------------+   http://127.0.0.1/MindBridge_backend/          | PDO (utf8mb4)
|  Android App          | ------------------------------------------------->+
|  (app, Retrofit)      |                                                   v
+-----------------------+                                   +-------------------------------+
                                                            |  MySQL Database (mindbridge)  |
                                                            +-------------------------------+
```

- **Authentication**: SHA-256 hashed Bearer tokens stored in `users.api_token_hash` with 30-day expiry (`api_token_expires`).
- **Role Isolation**:
  - `companion/chat.php` enforces `role === 'patient'` (returns HTTP `403` for non-patient accounts).
  - `caregiver/get_overview.php` enforces `role === 'caregiver'` and verifies `caregiver_patient.status = 'Approved'` before returning patient data.

---

## 4. Folder Structure

```text
web-app/
├── .env                        # Local environment variables (Vite proxy + media origin)
├── .env.example                # Environment template
├── index.html                  # App entry HTML + Plus Jakarta Sans font
├── package.json                # Dependencies & scripts (dev, build, preview)
├── tsconfig.json               # Strict TypeScript configuration
├── vite.config.ts              # Vite + Tailwind v4 + /api proxy to MindBridge_backend
└── src/
    ├── components/
    │   ├── PageHeader.tsx      # Consistent page header & action bar
    │   ├── RouteGuards.tsx     # ProtectedRoute, PatientOnlyRoute, CaregiverOnlyRoute, PublicOnlyRoute
    │   └── ui/                 # Reusable design system (Button, Input, Card, Badge, Table, Dialog, Skeleton, Toast, EmptyState)
    ├── hooks/
    │   ├── useAuth.ts          # Auth context hook
    │   ├── useDebouncedValue.ts# Debounced search hook
    │   └── useToast.ts         # Toast notification hook
    ├── layouts/
    │   ├── AppLayout.tsx       # Responsive shell with sign-out confirmation
    │   ├── AuthLayout.tsx      # Split-panel authentication layout
    │   ├── Navbar.tsx          # Dynamic route title, quick shortcuts, profile badge
    │   └── Sidebar.tsx         # Role-based desktop sidebar & mobile/tablet drawer
    ├── pages/                  # Lazy-loaded feature pages (27 routes)
    ├── routes/
    │   └── AppRoutes.tsx       # Code-split role-guarded routing table
    ├── services/
    │   ├── apiClient.ts        # Centralized Axios instance + ApiError + form/multipart helpers
    │   ├── authService.ts      # Login, signup, forgot/reset password
    │   ├── caregiverService.ts # Overview, medications, appointments, connections, updates
    │   ├── companionService.ts # AI Companion GET/POST
    │   ├── memoriesService.ts  # Memories, photo album, voice memories
    │   ├── profileService.ts   # Profile fetch & multipart image upload
    │   ├── scheduleService.ts  # Daily routines & reminders CRUD
    │   └── wellbeingService.ts # Check-in, places, people, prefs, helpful info, games, support, notifications
    ├── store/
    │   ├── AuthContext.tsx     # Auth state, session bootstrap via profile_fetch.php
    │   └── ToastContext.tsx    # Toast state with timer cleanup
    ├── types/
    │   └── api.ts              # Shared API & auth TypeScript interfaces
    └── utilities/
        ├── cn.ts               # Classname join utility
        ├── media.ts            # Relative upload path -> full backend URL resolver
        └── storage.ts          # LocalStorage token/user persistence
```

---

## 5. Android and Web Feature Comparison

| Feature / Screen | Android (`MainActivity.kt`) | Web (`web-app`) | Notes |
| :--- | :--- | :--- | :--- |
| Welcome / Login / Register / Reset Password | `WELCOME`, `LOGIN`, `REGISTER` | `/`, `/login`, `/register`, `/forgot-password` | Full parity with `auth/*.php` |
| Patient Home Dashboard | `HOME` | `/home` | Live stats, schedule toggle, mood check-in, progress, family updates |
| Daily Schedule & Reminders | `SCHEDULE`, `REMINDERS` | `/schedule`, `/reminders` | Full CRUD, date/period/category filters, debounced search |
| Daily Mood Check-In | `DAILY_CHECK_IN` | `/daily-check-in` | 5 server mood options + journal note |
| AI Companion & History | `COMPANION`, `AI_CONVERSATIONS` | `/companion`, `/companion/history` | Uses `companion/chat.php`; browser Web Speech API optional |
| Memories, Album & Voice | `MEMORY`, `MEMORY_DETAILS`, `ADD_MEMORY`, `ALBUM`, `VOICE` | `/memories`, `/memories/:id`, `/memories/add`, `/memories/album`, `/memories/voice` | Full CRUD, category filters, HTML5 `<audio>` playback |
| Important People & Safe Places | `IMPORTANT_PEOPLE`, `PLACES` | `/people`, `/places` | Full CRUD |
| Preferences & Helpful Info | `PREFERENCES`, `HELPFUL_INFO` | `/preferences`, `/helpful-info` | Read & save |
| Brain Games & Progress | `GAMES`, `GAME_PLAY`, `PROGRESS` | `/games`, `/progress` | Calm Memory Match saves scores to `progress/save_game_score.php` |
| Family Connections & Updates | `FAMILY_CONNECTION`, `FAMILY_UPDATES` | `/family`, `/family/updates`, `/caregiver/family-updates` | Approve/reject requests, send link requests, updates feed |
| Support & Emergency SOS | `SUPPORT` | `/support` | Emergency contact + SOS trigger with confirmation dialog |
| Caregiver Dashboard, Meds, Appointments | `CAREGIVER` | `/caregiver/dashboard`, `/caregiver/medications`, `/caregiver/appointments` | Multi-patient switcher, adherence bars, dose logging |
| Notifications, Profile, Settings, Privacy, About | `NOTIFICATIONS`, `MY_PROFILE`, `SETTINGS`, `PRIVACY`, `ABOUT` | `/notifications`, `/profile`, `/settings`, `/privacy`, `/about` | Includes multipart profile image upload |
| Offline On-Device LLM (`LiteRT-LM`) | `OnDeviceLlmService.kt` | Not applicable in browser | Native Android CPU inference cannot run in standard browsers |
| Native Alarms & FCM Push | `AlarmManager` / Firebase | Not applicable in browser | Web displays due notifications on `/notifications` |

---

## 6. API Integration Documentation

All services share `apiClient` (`src/services/apiClient.ts`), which reads `VITE_API_BASE_URL` and attaches `Authorization: Bearer <token>`:

- **Auth**: `POST auth/login.php`, `POST auth/signup.php`, `POST auth/forgot_password.php`, `POST auth/reset_password.php`
- **Profile**: `GET profile/profile_fetch.php`, `POST profile/profile_edit.php` (`multipart/form-data` with `profile_image` or `application/x-www-form-urlencoded`)
- **Schedule & Reminders**: `GET schedule/get_schedule.php`, `POST schedule/add_item.php`, `POST schedule/toggle_item.php`, `POST schedule/delete_item.php`, `GET reminders/get_reminders.php`, `POST reminders/add_reminder.php`, `POST reminders/edit_reminder.php`, `POST reminders/toggle_reminder.php`, `POST reminders/delete_reminder.php`
- **Companion**: `GET companion/chat.php`, `POST companion/chat.php`
- **Memories & Media**: `memories/*.php`, `album/*.php`, `voice/*.php`
- **Caregiver & Family**: `caregiver/get_overview.php`, `caregiver/get_medications.php`, `caregiver/add_medication.php`, `caregiver/delete_medication.php`, `caregiver/get_appointments.php`, `caregiver/request_link.php`, `medications/record_dose.php`, `family/get_connections.php`, `family/update_connection_status.php`, `familyupdates/get_updates.php`
- **Wellbeing & Safety**: `dailycheckin/*.php`, `importantpeople/*.php`, `places/*.php`, `preferences/*.php`, `helpfulinformation/*.php`, `progress/*.php`, `privacy/get_settings.php`, `support/*.php`, `notifications/*.php`

---

## 7. Database Integration Overview

The web app connects exclusively through the PHP backend to the `mindbridge` MySQL database (PDO `utf8mb4`), sharing tables including `users`, `caregiver_patient`, `daily_routines`, `reminders`, `medications`, `daily_checkins`, `memories`, `family_album`, `voice_memories`, `family_members`, `safe_places`, `user_preferences`, `helpful_information`, `game_sessions`, `ai_conversations`, `emergency_contacts`, and `notifications`.

---

## 8. AI, SLM and RAG Integration Details

- **Server Context Retrieval (`companion/chat.php`)**: On each `POST companion/chat.php` request, PHP retrieves the authenticated patient's routines, active medications, upcoming reminders, family members, approved memories, preferences, and caregiver/emergency contacts directly from MySQL and generates a context-aware, dementia-friendly response, persisting turns in `ai_conversations`.
- **Android On-Device SLM**: Android additionally runs `Qwen2.5-1.5B-Instruct Q8` locally via `LiteRT-LM`. Because browsers cannot execute native LiteRT-LM models, the web app uses `companion/chat.php` exclusively. No external vector DB, embeddings, or cloud AI API keys are used or exposed.

---

## 9. Installation and Execution Instructions

1. **Start Apache & MySQL** (XAMPP) serving `C:\xampp\htdocs\MindBridge_backend` on port `80` and MySQL on port `3306`.
2. **Install dependencies**:
   ```powershell
   cd "c:\Users\SCAD LAB\AndroidStudioProjects\mindbridge\web-app"
   npm.cmd install
   ```
3. **Run development server**:
   ```powershell
   npm.cmd run dev
   ```
   Open `http://localhost:5173/`.

---

## 10. Environment Variable Configuration

Configured in `.env` (and documented in `.env.example`):

```env
VITE_API_BASE_URL=/api
VITE_BACKEND_ORIGIN=http://localhost/MindBridge_backend
```

- `VITE_API_BASE_URL`: Base URL for Axios requests. In local dev, `/api` routes through Vite's proxy (`vite.config.ts`) to `http://localhost/MindBridge_backend`.
- `VITE_BACKEND_ORIGIN`: Origin used by `resolveMediaUrl()` to resolve relative upload paths (e.g., `uploads/profiles/...`).

---

## 11. Production Deployment Instructions

1. Update `.env` for your production host (for example, `VITE_API_BASE_URL=https://your-domain.com/MindBridge_backend` and `VITE_BACKEND_ORIGIN=https://your-domain.com/MindBridge_backend`).
2. Build static assets:
   ```powershell
   npm.cmd run build
   ```
3. Deploy the generated `dist/` folder to Apache, Nginx, or any static host, configured with SPA fallback routing to `index.html`.

---

## 12. Testing and Verification Report

Verified against the running Vite dev server (`http://127.0.0.1:5173`), XAMPP Apache (`httpd.exe`), and MySQL (`mysqld.exe`):

- **TypeScript & Production Build**: `npm.cmd run build` (`tsc -b && vite build`) passed with exit code `0` (`1714` modules transformed; entry JS `289.86 kB` / `95.45 kB` gzip + lazy-loaded route chunks).
- **HTTP Route Availability**: `/`, `/login`, `/register`, `/forgot-password`, `/design-system` all returned HTTP `200`.
- **Authentication Flow**: Verified `auth/signup.php`, `auth/login.php`, `profile/profile_fetch.php` with Bearer token, `auth/forgot_password.php`, and `auth/reset_password.php` end-to-end using temporary test accounts.
- **Role Isolation**: Verified Caregiver token receives HTTP `403` on patient-private `companion/chat.php`.
- **Cross-Platform Sync (Web <-> Android)**:
  - Created schedule, reminder, memory, AI Companion message, and multipart profile PNG upload via Web (`/api/*`), and verified all 5 appeared on Android's `BASE_URL` (`http://127.0.0.1/MindBridge_backend/`).
  - Toggled schedule completion and edited reminder title via Android's `BASE_URL`, and verified the updated state appeared on Web.
  - All temporary test records and uploaded test files were removed afterward.

---

## 13. Known Limitations

- **On-Device Offline AI**: Browser clients cannot run Android's native `LiteRT-LM Qwen2.5-1.5B` offline model; AI Companion on web requires connectivity to `companion/chat.php`.
- **Browser Voice Features**: Voice input (`SpeechRecognition`) and spoken replies (`speechSynthesis`) depend on browser support and fall back gracefully to typed English chat when unavailable.
- **Push Notifications & Background Alarms**: Web users view alerts on `/notifications`; native background alarms and FCM push notifications remain Android-only.
- **Physical Device UI Walkthrough**: No Android device/emulator was attached via ADB during verification, so Android-side checks were executed against Android's exact `BASE_URL` HTTP endpoints.
