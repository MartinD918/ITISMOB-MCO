# Claude Code — project notes

**Read [`AGENTS.md`](AGENTS.md) first.** Start every session with **`/continue_ITISMOB-MCO`**.

- Fast mode: no GSD planning phases here. Pick the next unchecked item in
  `.planning/STATE.md` → test first for logic → build the screen → emulator check →
  changelog + STATE → commit on a branch.
- Sanson (the owner) owns: Resident Search (attending), Notifications, Export. Those get
  polish first; teammates' screens are theirs to finish — don't rewrite them unasked.
- Build from the shell needs
  `JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"` and a
  `local.properties` with `sdk.dir=/Users/miguelsanson/Library/Android/sdk`.
- Emulator: `~/Library/Android/sdk/emulator/emulator -avd Pixel_9_Pro_API36`, then
  `./gradlew installDebug` and
  `adb shell am start -n com.itismob.s01.dumpit.theodore.mco2/.ui.auth.LoginActivity`.
  Reset sample data: `adb shell pm clear com.itismob.s01.dumpit.theodore.mco2`.
- The owner is not a professional developer: short plain replies, one recommendation,
  and say what was tested on the emulator versus inferred.
