---
description: Start of any session in ITISMOB-MCO (MedVault) — pick up where the project stands and keep building.
---

1. Read `AGENTS.md`, `CLAUDE.md` and `.planning/STATE.md`. Run `git status`, `git branch --show-current` and `git log --oneline -5`.
2. Run the gate (`./gradlew testDebugUnitTest assembleDebug` with JAVA_HOME set as in CLAUDE.md) so you know the starting point is green.
3. Tell the owner in 3 lines: where things stand, the next step (first unchecked item in STATE.md, Sanson's items first), and anything you need from them.
4. Build the next item: test first for logic, then the screen, then an emulator check. Update STATE.md and CHANGELOG.md and commit after every screen.
