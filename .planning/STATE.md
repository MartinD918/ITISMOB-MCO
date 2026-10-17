# MedVault — state

**Branch:** `foundation` · **MCO2 due:** 2026-10-31 · Gate: green (104 unit tests).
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

## Next
- Teammates review their screens and polish (each class header names the owner).
- Open a PR `foundation` → `master` when the owner says so.

## Gotchas
- `gradlew` needed `chmod +x` (repo came from Windows); `local.properties` is per-machine.
- Sample data is generated relative to today; clear app data to re-seed.
- Patient name must never appear outside the owning resident's views (edit history stores "(private)").
- Agent worktrees used: `../ITISMOB-MCO-wt/{resident,attending}` (merged and removed).
