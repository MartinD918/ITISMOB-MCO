# MedVault — state

**Branch:** `foundation` · **MCO2 due:** 2026-10-31 · Gate: green at foundation commit.
Legend: ✅ built + checked on emulator · 🟡 built, not yet checked on emulator · ⬜ not started

## Foundation (Sanson)
- ✅ Gradle: MPAndroidChart (JitPack), RecyclerView, ViewPager2, minSdk 26
- ✅ Models, SQLite `DbHelper`, repositories, `SessionManager`, sample data (≈400 cases, 15 users)
- ✅ Reference lists JSON → SQLite cache (`ReferenceRepository`)
- ✅ Theme (HCI palette), icons, shared `CaseAdapter`, `StatusBadge`, `UiUtils`
- ✅ Log-In with remembered session + demo chips (Chiuten's screen, done)
- ✅ `MainActivity` + Universal Task Bar per role (resident / attending / admin), unread badge
- ✅ Placeholder for every other screen; all Activities in the manifest

## Sanson
- ⬜ Attending – Resident Search & Filter (surname, first name, year level, medical school)
- ⬜ Attending – Resident Search Result (name, year level, attending in charge, medical school)
- ⬜ Notifications page + ReminderGenerator (incomplete, approved/flagged, evaluation)
- ⬜ Export Case Summary (counts by procedure, role per procedure, complexity per procedure; PDF + CSV)

## Teammates (first versions built by the foundation pass; owners polish)
- ⬜ Dumpit — Resident Dashboard, List of Patient Case Log, Resident Search & Filter
- ⬜ Estrella — Attending Dashboard, Patient Case Log (new / edit / history), Attending Case Search & Results
- ⬜ Navato — Profile, Attending – Resident List, Resident – Search Results
- ⬜ Chiuten — Attending Review, Admin Add Account
- ⬜ Admin overview + user management (unassigned)

## Gotchas
- `gradlew` needed `chmod +x` (repo came from Windows); `local.properties` is per-machine.
- Sample data is generated relative to today; clear app data to re-seed.
- Patient name must never appear outside the owning resident's views.
