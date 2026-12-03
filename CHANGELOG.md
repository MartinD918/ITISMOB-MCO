# Changelog

## 2026-12-03
- WBS updated: Cloud Sync (Firebase) column for Dumpit's work, Documentation & Demo column from the group's section split, cover names (docs/mco3/MedVault_MCO3_WBS.docx, diagrams/make_wbs.py, wbs_1/wbs_2) — Sanson
- Codebase Overview section for the MCO3 technical documentation, updated for the Firebase sync (docs/mco3/codebase_overview.html) — Sanson

## 2026-12-02
- 11:22 — Refresh open screens when cloud cases update, warn the user if cloud saving fails, and create Firebase accounts when an admin adds a new user (Refreshable, FirestoreDataRepository, CaseRepository, MainActivity, CaseListFragment, ReviewQueueFragment, ResidentDashboardFragment, AttendingDashboardFragment, AddAccountActivity) — Dumpit

## 2026-11-22
- 00:12 — Added Firebase Auth and Firestore libraries to the project (build.gradle.kts, app/build.gradle.kts) — Dumpit
- 11:36 — Connected login and logout to Firebase Auth while keeping local profiles for role routing (LoginActivity, SessionManager, strings.xml, STATE.md, AGENTS.md) — Dumpit
- 13:46 — Added Firestore profile and case syncing with SQLite caching while keeping patient names on-device only (FirestoreDataRepository, UserRepository, CaseRepository, LoginActivity, MainActivity, firestore.rules, docs/firebase, README, DbHelper, STATE.md) — Dumpit

## 2026-10-17
- 12:00 — Foundation: data layer (SQLite + repositories + sample data), reference lists JSON, theme, Log-In, role-based Universal Task Bar, placeholders for every screen, dev kit files (AGENTS.md, CLAUDE.md, STATE.md) — Sanson
- 12:30 — CaseStats shared counting util + tests — Sanson
- 13:00 — Resident Search & Filter + Results; Notifications page + reminders; Export Case Summary (PDF/CSV) — Sanson
- 13:10 — First versions of teammates' screens merged: resident dashboard, My Cases, case form/details/search (team-resident); attending dashboard, review queue/review, resident list/detail, profile, admin screens (team-attending) — built with AI help, owners to review
- 13:20 — Edit history no longer stores patient names; monthly trend chart uses straight lines — Sanson
- 12:40 — Emulator pass on all teammate screens; fixed TPAL warning for pregnant patients (CaseValidator + tests) and hid "Remove photo" when there is no photo (EditProfileActivity) — Sanson

## 2026-10-18
- 19:38 — Ensured search result items always display the assigned resident name — Navato

## 2026-11-16
- 20:50 — Phone notifications: new in-app notifications are posted to the phone's notification shade (grouped, max 3 + summary), daily 8:00 AlarmManager reminder check re-armed after reboot, Android 13 permission prompt, tap opens Alerts; DB v2 adds `notifications.is_pushed` (PushRules + tests, PhoneNotifier, ReminderAlarm, MainActivity, NotificationRepository, DbHelper) — Sanson
- 21:10 — MCO3 emulator QA pass on every screen for resident, attending and admin. Fixed: sample data left an "approved" notification on demo cases that were reset to pending (SampleData); procedure bar chart cut off the first letter of long names (ResidentDashboardFragment — Dumpit's screen); "Edit case" button covered the last card (activity_case_detail.xml — Estrella's screen). Checked and working: login, dashboards, My Cases, case details/edit/history, New Log validation + ownership lock, both case searches + filters, resident search, review approve → resident phone notification, profile/edit profile, export PDF, admin users/edit/add-account validation — Sanson
- 21:25 — MCO3 diagrams: use case, architecture and SQLite tables (docs/mco3/diagrams, generator script + SVG + PNG); comments, README and AGENTS.md now say "no backend, bundled reference lists" instead of Firebase/HTTPS (DbHelper, ReferenceRepository, LoginActivity, User, reference_lists.json) — Sanson

## 2026-11-17
- 13:40 — Passwords are now stored as salted PBKDF2-SHA256 hashes instead of plain text; DB v3 upgrade hashes existing accounts; login and change-password verify the hash (PasswordHasher + tests, UserRepository, SampleData, DbHelper, EditProfileActivity). Checked on the emulator: v1→v3 upgrade, wrong password refused, change password, fresh install — Sanson
- 14:20 — MCO3 documentation: technical documentation (all five sections, 38 screenshots, 3 diagrams, full data dictionary) and Work Breakdown Structure filled into the course templates, with PDF copies (docs/mco3: build_docs.py, diagrams/make_wbs.py, *.docx, *.pdf, README.md). WBS cover has highlighted blanks for section and degree programs — Sanson

