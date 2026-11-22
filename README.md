# MedVault

Patient case log and training progress tracker for PGH OB-GYN residents.
ITISMOB (Mobile Development) group project — Chiuten, Dumpit, Estrella, Navato, Sanson.

## Run it
Open in Android Studio and run the `app` configuration, or from a terminal:
`./gradlew installDebug`. The app starts at Log-In.

Prototype demo accounts (password `medvault123`; tap the chips on the login screen):

| Role | Email |
|---|---|
| Resident | elara.deguzman@pgh.ph |
| Attending | roberto.cruz@pgh.ph |
| Admin | admin@pgh.ph |

All patient data is **sample data** generated on first launch (no real patients).

## How it is built
- Java + XML views, Material 3. Bottom tabs are Fragments in `MainActivity`; other screens are Activities.
- Firebase Authentication for credentials; Firestore for account profiles and shared case records.
- SQLite (`data/DbHelper`) remains the on-device cache behind repositories; login session is in SharedPreferences.
- Dropdown lists and board minimums come from `assets/reference_lists.json` (bundled with the app, cached in SQLite).
- See `docs/firebase/FIRESTORE_SETUP.md` to create user profile documents and publish `firestore.rules`.
- Charts: [MPAndroidChart](https://github.com/PhilJay/MPAndroidChart).
- See `AGENTS.md` for screen ownership and team rules.

## AI use disclosure
Parts of this project were built with the help of Claude Code (Anthropic) and OpenAI Codex under the
direction of a group member, per the course GenAI policy. Every change is listed in
`CHANGELOG.md`; generated code is reviewed and tested by the group.
