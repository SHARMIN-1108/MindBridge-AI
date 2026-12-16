# MindBridge — API & Database Inventory

## Key Backend Endpoints (`http://localhost/MindBridge_backend/`)
| Module | Endpoints | Auth Required |
|---|---|---|
| Auth | `POST auth/login.php`, `POST auth/signup.php`, `POST auth/logout.php`, `POST auth/forgot_password.php`, `POST auth/reset_password.php` | Public (`logout.php` requires Bearer) |
| Dashboard | `GET dashboard/summary.php`, `GET caregiver/get_overview.php` | Bearer Token |
| Reminders | `GET reminders/get_reminders.php`, `POST add_reminder.php`, `POST edit_reminder.php`, `POST toggle_reminder.php`, `POST acknowledge_reminder.php`, `POST delete_reminder.php` | Bearer Token |
| Schedule | `GET schedule/get_schedule.php`, `POST add_item.php`, `POST toggle_item.php`, `POST delete_item.php` | Bearer Token |
| Caregiver | `GET caregiver/get_medications.php`, `POST add_medication.php`, `POST record_dose.php`, `POST delete_medication.php`, `GET get_appointments.php`, `POST request_link.php` | Bearer Token + Approved Link |
| Memories & Media | `GET/POST memories/*`, `GET/POST album/*`, `GET/POST voice/*`, `GET/POST media/*` | Bearer Token |
| People & Places | `GET/POST importantpeople/*`, `GET/POST places/*` | Bearer Token |
| Preferences & Info | `GET/POST preferences/*`, `GET/POST helpfulinformation/*`, `GET/POST dailycheckin/*` | Bearer Token |
| Games & Progress | `GET games/get_games.php`, `POST progress/save_game_score.php`, `GET progress/get_progress.php` | Bearer Token |
| Notifications & Support | `GET/POST notifications/*`, `GET/POST family/*`, `GET/POST familyupdates/*`, `GET/POST privacy/*`, `GET/POST support/*` | Bearer Token |
| AI & RAG | `GET/POST companion/chat.php`, `GET aiconversations/get_conversations.php`, `GET ai/get_recommendations.php`, `POST ai/retrieve_knowledge.php` | Bearer Token |

## Database Tables (`mindbridge_test`, 22 Tables)
All 22 production table structures from `mindbridge` are cloned into `mindbridge_test` with zero production user rows.
