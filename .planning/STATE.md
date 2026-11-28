# MedVault — state

**Branch:** `firebase-sdk-setup` · **MCO3 due:** 2026-12-03 (app + technical docs + WBS).
Course requirement clarified 2026-11-22: Firebase Auth + Firestore are required; migration from local SQLite/sample data is underway. Bundled reference lists remain the offline fallback.
Legend: ✅ built + checked on emulator · 🟡 built, not yet checked on emulator · ⬜ not started

## Foundation (Sanson)
- ✅ Gradle: MPAndroidChart (JitPack), RecyclerView, ViewPager2, minSdk 26
- ✅ Models, SQLite `DbHelper`, repositories, `SessionManager`, sample data (≈400 cases, 15 users)
- ✅ Reference lists JSON → SQLite cache (`ReferenceRepository`)
- ✅ Theme (HCI palette), icons, shared `CaseAdapter`, `StatusBadge`, `UiUtils`
- ✅ Log-In with remembered session + demo chips (Chiuten's screen, done)
- 🟡 Firebase Auth sign-in uses the matching Firestore `users/{uid}` profile for role/activation; SQLite retains the local screen cache (not emulator checked)
- ✅ `MainActivity` + Universal Task Bar per role (resident / attending / admin), unread badge
- ✅ Placeholder for every other screen; all Activities in the manifest

## Sanson
- ✅ Attending – Resident Search & Filter (surname, first name, year level, medical school, only-mine switch)
- ✅ Attending – Resident Search Result (name, year level, attending in charge, medical school; tap → resident)
- ✅ Notifications page + ReminderGenerator (incomplete, approved/flagged, evaluation ≤30 days, attending "to review")
- ✅ Export Case Summary (preview; PDF multi-page + CSV via share sheet; resident / attending / admin scopes)

## Teammates (first versions built 2026-10-17 by the foundation pass; owners polish)
All checked on the emulator 2026-10-17 (second pass):
- ✅ Dumpit — Resident Dashboard (charts, requirements, countdown), My Cases
- ✅ Dumpit / Estrella / Navato — Case Search & Filter + results (resident + attending filters, filter sheet, date range picker, "include residents I do not supervise")
- ✅ Estrella — New Log full save (dropdowns, date pickers, ownership lock, validation) → attending gets "New case to review"; incomplete log → reminder
- ✅ Estrella — Edit case + edit history ("(empty) → Live Birth…"); Case Details hides patient name from attendings
- ✅ Estrella — Attending Dashboard (tiles, bars, pie slideshow swipes, progress rows expand, workload)
- ✅ Chiuten — Review Queue + Attending Review (approve → resident notified); Admin Add Account (validation, creates account)
- ✅ Navato — Profile, Edit Profile (photo picker opens, years + certification saved), Resident List → Resident Detail tabs
- ✅ Admin overview, user management, Edit User (deactivate → login refused)

Fixed in the second pass: TPAL warning wrongly fired for pregnant patients (G counts the current pregnancy); "Remove photo" showed with no photo.

## MCO3 (Sanson, 2026-11-16)
- 🟡 Firebase Auth + Firestore profile and case sync implemented; `firestore.rules` and setup steps added. Initial UID profile documents and Rules still need to be entered/published in Firebase Console, then emulator checked. Patient names remain device-local; reference lists stay local JSON/SQLite.
- ✅ Phone notifications (shade + daily 8:00 alarm + permission + tap → Alerts)
- ✅ Emulator QA + fix pass, every screen, all roles (3 fixes; screenshots in `docs/mco3/screenshots`)
- ✅ Screenshots + architecture / use-case / database diagrams (`docs/mco3/diagrams`, regenerate with `python3 docs/mco3/diagrams/make_diagrams.py`)
- ✅ Passwords hashed (PBKDF2, DB v3)
- ✅ Final Project doc (all 5 sections) + WBS in `docs/mco3/` (rebuild: `docs/mco3/README.md`). Group still fills the WBS cover blanks (section, programs) and reviews their sections.
- ✅ Pushed `v1-sanson` and merged to `master` (2026-11-17)

## Next (before 2026-12-03)
- Group fills the WBS cover blanks (class section, degree programs) and reviews their own sections in `docs/mco3/*.docx`.
- Submit: Android Studio → File → Manage IDE Settings → Export to Zip file, plus the two documents.

## Gotchas
- `gradlew` needed `chmod +x` (repo came from Windows); `local.properties` is per-machine.
- Sample data is generated relative to today; clear app data to re-seed.
- Patient name must never appear outside the owning resident's views (edit history stores "(private)").
- DB is version 3: v2 added `notifications.is_pushed`, v3 hashed passwords (PasswordHasher). Demo password is still `medvault123`.
- Agent worktrees used: `../ITISMOB-MCO-wt/{resident,attending}` (merged and removed).
