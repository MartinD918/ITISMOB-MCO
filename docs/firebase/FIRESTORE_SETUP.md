# Firestore setup for MedVault

This build uses Firebase Authentication for credentials and Cloud Firestore for account profiles and case records. The app still uses SQLite as its on-device cache, and reference dropdowns/board requirements remain in `assets/reference_lists.json` and SQLite.

## 1. Add the initial profile documents

Authentication accounts alone do not contain MedVault roles. For each of the three demo accounts, open **Authentication → Users**, copy its full UID, then open **Firestore Database → Data → Start collection**. Create a `users` collection and one document whose document ID is that exact Auth UID.

Use these fields (types matter):

| Account | `local_id` (number) | `role` (string) | `active` (boolean) | `first_name` | `last_name` | `attending_id` (number) |
|---|---:|---|---|---|---|---:|
| `admin@pgh.ph` | 1 | `ADMIN` | true | `Department` | `Administrator` | 0 |
| `roberto.cruz@pgh.ph` | 2 | `ATTENDING` | true | `Roberto` | `Cruz` | 0 |
| `elara.deguzman@pgh.ph` | 5 | `RESIDENT` | true | `Elara` | `De Guzman` | 2 |

The local IDs match the app's deterministic demo data. Do not put passwords or patient names in Firestore user documents. Additional profile fields (such as `specialty`, `medical_school`, `year_level`, and `rotation`) can be added as strings/numbers as appropriate.

## 2. Deploy security rules

Open **Firestore Database → Rules**, replace the starter rules with the contents of the repository's [`firestore.rules`](../../firestore.rules), and click **Publish**. The rules require a `users/{Auth UID}` profile, enforce role-scoped case reads and updates, and reject any case document containing `patient_name`.

## 3. Use it in the app

After profiles and rules are published, sign in with one of the matching Auth accounts. Login reads that UID's Firestore profile and checks that its local ID and role match the app's seeded account. Case records created, edited, or reviewed in the app are written to the `cases` collection. A role-scoped listener copies permitted cloud cases into the SQLite cache. The patient-name field stays local to the device.

Firebase Auth credentials and Firestore profile docs are separate steps. The current prototype's **Admin → Add Account** only creates a local SQLite account; it does not provision a Firebase Auth user or cloud profile. New users must currently be created in Firebase Authentication and given a matching Firestore profile by an administrator.

## Current boundaries

- Existing synthetic sample cases are not bulk-uploaded. Cases created or changed in the app are synced.
- SQLite remains the cache used by the existing synchronous screens; edits queue through Firestore's Android SDK when offline.
- Profile changes and activation changes sync only for accounts that already have a matching `users/{uid}` profile.
- `patient_name` is intentionally omitted from every Firestore case write and preserved only in the device cache.
- Reference lists are not fetched from Firestore in this implementation.
