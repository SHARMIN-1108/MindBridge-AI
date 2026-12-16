# MindBridge — Database Inventory (`mindbridge_test`)

- **Engine**: MySQL 8 / MariaDB via XAMPP (`127.0.0.1:3306`, `utf8mb4`).
- **Isolation**: Dedicated schema `mindbridge_test` with identical schema structure to `mindbridge` (22 tables) and only synthetic `@mindbridge.test` accounts.
- **Core Tables**: `users`, `user_sessions`, `caregiver_patient`, `reminders`, `daily_routines`, `medications`, `memories`, `family_album`, `voice_memories`, `important_people`, `safe_places`, `user_preferences`, `helpful_information`, `daily_checkins`, `game_sessions`, `activity_progress`, `notifications`, `task_alarm_tracking`, `emergency_contacts`, `family_members`, `family_updates`, `ai_conversations`.
