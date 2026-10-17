# MedVault — state

**Branch:** `foundation` · **MCO2 due:** 2026-10-31 · Gate: green (102 unit tests).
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
- ✅ Attending – Resident Search & Filter (surname, first name, year level, medical school, only-mine switch)
- ✅ Attending – Resident Search Result (name, year level, attending in charge, medical school; tap → resident)
- ✅ Notifications page + ReminderGenerator (incomplete, approved/flagged, evaluation ≤30 days, attending "to review")
- ✅ Export Case Summary (preview; PDF multi-page + CSV via share sheet; resident / attending / admin scopes)

## Teammates (first versions built 2026-10-17 by the foundation pass; owners polish)
- ✅ Dumpit — Resident Dashboard (charts, requirements, countdown), My Cases
- 🟡 Dumpit / Estrella / Navato — Case Search & Filter + results (built, tests pass, not opened on emulator)
- ✅ Estrella — Case Details + edit history · 🟡 Case form: validation + ownership lock checked, a full save not yet tapped through
- ✅ Estrella — Attending Dashboard (top half checked; pie slideshow + progress table not yet looked at)
- ✅ Chiuten — Review Queue + Attending Review (approve flow → resident notified) · 🟡 Admin Add Account (opens, not filled)
- ✅ Navato — Profile + log out · 🟡 Edit Profile, Resident List, Resident Detail tabs (not opened)
- ✅ Admin overview + user management · 🟡 Edit User

## Next
- Teammates review their screens and polish (each class header names the owner).
- Emulator pass on the 🟡 items above.
- Open a PR `foundation` → `master` when the owner says so.

## Gotchas
- `gradlew` needed `chmod +x` (repo came from Windows); `local.properties` is per-machine.
- Sample data is generated relative to today; clear app data to re-seed.
- Patient name must never appear outside the owning resident's views (edit history stores "(private)").
- Agent worktrees used: `../ITISMOB-MCO-wt/{resident,attending}` (merged and removed).
