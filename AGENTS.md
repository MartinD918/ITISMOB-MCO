# Rules for anyone (person or AI agent) working on MedVault

**MedVault** — ITISMOB MCO group project: an Android app where PGH OB-GYN residents log
patient cases, attendings review them, and an admin manages accounts.
Proposal: MCO1. **MCO2 = interactive prototype, due 2026-10-31** (graded on UX: content
organization, navigation, clear view titles, intended message, goals per proposal, theme).
MCO3 = final app + technical documentation (incl. database data dictionary).

Stack: **Java + XML views**, `findViewById`, Material 3, RecyclerView, Fragments for the
bottom tabs, Activities for everything else, SQLite + SharedPreferences, MPAndroidChart for
charts. No Kotlin, no Compose, no ViewBinding. Firebase Authentication + Cloud Firestore are
required course integrations; the app is migrating from sample-data repositories. Screens
should only talk to repositories, never SQL.

## Who owns what

| Owner | Screens (class) |
|---|---|
| Chiuten | Log-In (`ui/auth/LoginActivity`), Admin Add Account (`ui/admin/AddAccountActivity`, was "Registration"), Attending Review (`ui/review/CaseReviewActivity` + `ReviewQueueFragment`) |
| Navato | Profile (`ui/profile/ProfileFragment`, `EditProfileActivity`), Attending – Resident List (`ui/attending/ResidentListFragment`, `ResidentDetailActivity`), Resident – Search Results (results list in `CaseSearchActivity`) |
| Dumpit | Resident Dashboard (`ui/resident/ResidentDashboardFragment`), List of Patient Case Log (`ui/cases/CaseListFragment`), Resident – Search & Filter (`CaseSearchActivity`, resident filters) |
| Estrella | Attending Dashboard (`ui/attending/AttendingDashboardFragment`), Patient Case Log new/edit/history (`ui/cases/CaseFormActivity`, `CaseDetailActivity`), Attending – Case Search & Filter + Results (`CaseSearchActivity`, attending filters) |
| Sanson | Attending – Resident Search & Filter + Results (`ui/search/ResidentSearchActivity`), Notifications (`ui/notifications/NotificationsFragment`, `ReminderGenerator`), Export Case Summary (`ui/export/ExportSummaryActivity`) |
| (unassigned) | Universal Task Bar (`MainActivity`), Admin overview / user management (`ui/admin/*`) — built as part of the foundation |

## Shared pieces — use them, don't copy them

- **Data:** `data/UserRepository`, `CaseRepository`, `NotificationRepository`,
  `ReferenceRepository` (dropdown lists + board minimums from `assets/reference_lists.json`),
  `SessionManager` (who is logged in). Sample data: `data/SampleData` — demo password
  `medvault123` for `elara.deguzman@pgh.ph` (resident), `roberto.cruz@pgh.ph` (attending),
  `admin@pgh.ph` (admin).
- **Models:** `model/User`, `PatientCase` (status / complexity / category constants),
  `CaseEdit`, `AppNotification`, `Requirement`.
- **UI:** `ui/common/UiUtils.setupScreen(...)` for every Activity (toolbar + insets),
  `CaseAdapter` / `item_case.xml` for every case list, `StatusBadge` for status pills,
  `view_toolbar.xml` include. Colours in `values/colors.xml` (HCI palette).
- **Privacy rule:** `PatientCase.getPatientName()` may only be shown to the resident who
  owns the case. Never in attending/admin screens, exports, or notifications.
- **Intent extras:** `public static final String EXTRA_...` on the receiving Activity
  (e.g. `CaseDetailActivity.EXTRA_CASE_NUMBER`). Every Activity is already in the manifest.

## Rule 1 — Check first, then build

- Plain-Java logic (filtering, counting, validation, text building) goes in `util/` with a
  JUnit test in `app/src/test` written **before** the code, and watched failing.
- Screens are checked on the emulator: open the screen, do the action, confirm the result.
- Never weaken a test to get green.

## Rule 2 — The gate (run before every commit)

```bash
export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"
./gradlew testDebugUnitTest assembleDebug
```

## Rule 3 — Course style

- Model classes: private fields, constructor, getters/setters. Adapter + ViewHolder with `bindData(...)`.
- All visible text in strings files — **each feature has its own `values/strings_<feature>.xml`**
  so people don't edit the same file. Ids like `emailEt`, `loginBtn`, `casesRv`.
- Root layout id `main`; toolbar via `<include layout="@layout/view_toolbar" />`.
- Short Javadoc on each class naming the screen and owner; numbered step comments (`// 1. ...`).

## Rule 4 — Document every change

Every change gets a timestamped line in `CHANGELOG.md` under today's `## YYYY-MM-DD`
heading (`- HH:MM — what changed (files) — who`). AI use is disclosed in `README.md`.

## Rule 5 — Leave the repo ready for whoever comes next

Update `.planning/STATE.md` after every screen that lands, and commit. Work on a branch and
open a PR into `master`; don't push straight to `master`.

## Submitting MCO2

Android Studio → **File → Manage IDE Settings → Export to Zip file** (not a plain zip).
