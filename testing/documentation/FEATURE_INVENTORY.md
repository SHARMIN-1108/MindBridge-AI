# MindBridge — Feature, API & Database Inventory

## Feature Modules
1. Authentication & Multi-Account Switching (`auth/login.php`, `signup.php`, `logout.php`, `forgot_password.php`, `reset_password.php`)
2. Patient & Caregiver Dashboards (`dashboard/summary.php`, `caregiver/get_overview.php`)
3. Reminders & 15-min Repeat Alarms (`reminders/get_reminders.php`, `add_reminder.php`, `edit_reminder.php`, `toggle_reminder.php`, `acknowledge_reminder.php`, `delete_reminder.php`, `notifications/get_due_alarms.php`)
4. Daily Schedule (`schedule/get_schedule.php`, `add_item.php`, `toggle_item.php`, `delete_item.php`)
5. Medications & Appointments (`caregiver/get_medications.php`, `add_medication.php`, `record_dose.php`, `delete_medication.php`, `get_appointments.php`)
6. Memories, Family Album & Voice Memories (`memories/*`, `album/*`, `voice/*`)
7. Important People & Safe Places (`importantpeople/*`, `places/*`)
8. Things I Like Preferences & Helpful Information (`preferences/*`, `helpfulinformation/*`)
9. Brain Games (3 Games: Match the Pictures, Remember the Objects, Complete the Pattern) & Progress (`games/*`, `progress/*`)
10. Daily Check-In, Family Connections, Family Updates, Privacy, Profile, Notifications, Emergency Support (`dailycheckin/*`, `family/*`, `familyupdates/*`, `privacy/*`, `profile/*`, `notifications/*`, `support/*`)
11. AI Companion, On-Device TFLite Mood Cue, Python Recommendations & Python TF-IDF RAG (`companion/chat.php`, `aiconversations/*`, `ai/get_recommendations.php`, `ai/retrieve_knowledge.php`)

## Database Tables (`mindbridge` / `mindbridge_test`, 22 Tables)
`activity_progress`, `ai_conversations`, `caregiver_patient`, `daily_checkins`, `daily_routines`, `device_tokens`, `emergency_contacts`, `family_album`, `family_members`, `family_updates`, `game_sessions`, `helpful_information`, `medications`, `memories`, `notifications`, `reminders`, `safe_places`, `task_alarm_tracking`, `user_preferences`, `user_sessions`, `users`, `voice_memories`.
