# IsaacDroid: specification

*French translation: [SPEC.fr.md](SPEC.fr.md). This English version is authoritative.*

## What it is
IsaacDroid is a personal, unofficial Android (arm64) port of **The Binding of Isaac: Repentance+**, a modified version of
[TboiDroid Duo](https://github.com/espi0207/tboidroid-duo) v0.3.0 by espi0207. The main target is the AYN Thor (Android 13).
The player brings their own copy of the game from Steam (v1.9.7.22, the only version supported).

## What it is not
- It distributes **no code and no files of the game**. The game's program is translated on the player's device, from the
  player's own `isaac-ng.exe`.
- It is not TboiDroid Duo, and neither espi0207 nor the game's owners (Nicalis, Edmund McMillen) endorse it.
- It keeps none of these Duo features: second screen, playing together, mod library.

## Constraints
- **C-1** GPL-3.0. Credits are kept, including NOTICE 7(b): "Based on TboiDroid Duo by espi0207,
  https://github.com/espi0207/tboidroid-duo" appears in the README and in the app's About text.
- **C-2** It is marked as a modified version, with the date (NOTICE 7(c)). Its own name, icon and application id are used, never "TboiDroid Duo" (7(e)).
- **C-3** Android 11 (API 30) or later, arm64-v8a only.
- **C-4** No game file, `isaac-ng.exe`, translated or lifted game code, save file or signing key in git, in CI
  artifacts or in an APK.
- **C-5** *Withdrawn (2026-12-25): TboiDroid Duo is no longer installed on the Thor. C-2 keeps the application id distinct.*

## Requirements

Each requirement has an acceptance criterion (**AC**) that can be checked.

### v1.0.0: IsaacDroid on the official native library
- **R-01 Identity.** App label "IsaacDroid" in every language. Application id `io.github.ygr671.isaacdroid`. No
  `io.github.espi0207` id left in the manifest or the Java code.
  *AC:* `aapt2 dump badging` shows the id and the label, and `grep -r io.github.espi0207 android/AndroidManifest.xml android/java` finds nothing.
- **R-02 Game category.** `android:appCategory="game"` on the application.
  *AC:* present in `aapt2 dump xmltree` of the APK manifest.
- **R-03 Package without rebuilding the native code.** The APK is built from the `libisaac-1.9.7.22.so` and
  `libopenal.so` of the official TboiDroid Duo 0.3.6 APK, whose SHA-256 is checked against the release's `SHA256SUMS.txt`.
  A game of another version, already imported or being imported, is refused with the version that is needed; importing
  the right one over it keeps the saves. Languages added on their own have to be of that version too.
  *AC:* the build fails if the checksum differs, and the APK starts a run on the Thor. After updating the app over a
  game of the version before, *Play* is off until v1.9.7.22 is imported, and the saves are still there.
- **R-04 No second screen.** `DuoPanel`, `PanelBack`, `android/assets/panel/`, `android/texts/`, their manifest entries
  and the `REORDER_TASKS` permission are removed. The app opens no window and no activity on another display: what the
  lower screen shows is up to the device.
  *AC:* the APK has no `assets/panel/`; `NativeBridge` declares no `panel*`, `setPanel*`, `saveSoon` or `menuState`; on
  the Thor, during a run, `dumpsys activity activities` and `dumpsys window windows` show nothing of the app on the
  lower display, coins, bombs and keys are drawn on the top screen, and logcat shows no crash.
- **R-05 No playing together in the app.** `Together`, its menu entries, `meet/`, `pc-link/` and the
  `ACCESS_WIFI_STATE` and `CHANGE_WIFI_MULTICAST_STATE` permissions are removed; `WAKE_LOCK` stays for R-14 only. The app never calls the
  `net*` natives and contacts no meeting place or STUN server. Known limit: the game's own *Online* menu is still
  answered by the official library. It is unsupported in v1.0.x and goes with R-21.
  *AC:* `INTERNET` and `WAKE_LOCK` are the only permissions of the APK; the start menu has no *Play together* entry; `classes.dex`
  contains neither `workers.dev` nor `stun.`; the README states the limit on the *Online* menu.
- **R-06 No mod library.** `ModLibrary`, `ModZip`, `BundledMods` and their tests are removed, with every download of a
  mod and adding a ZIP. The *Mods* page stays for the player's own mods: list, turn on or off, remove, add from a
  folder. The Steam import copies the game only, no mod. The app no longer turns on the game's charge bars. Mods and
  options already on the device are left as they are. What the rest of the app needs from these classes (finding the
  game, reading and writing files, the copies of the runs in progress, which mods hold achievements back) moves first to
  `GameFiles`, a class with no Android import.
  *AC:* `classes.dex` contains neither `gamebanana` nor `codeload.github.com`; on the Thor, a mod added from a folder
  appears in the game and can be turned off and removed, a mod installed before the update is still listed, and a Steam
  import adds nothing to `mods/`.
- **R-07 What stays works.** Import from the Steam folder, saves, saving on leaving and Continue, touch controls,
  controller, language, Steam sign-in, achievements, the player's own mods,
  the copies of the progress and those of the runs in progress.
  *AC:* the device test list (below) passes.
- **R-08 Play time on Steam.** With a Steam account signed in, the time played counts on it, as with the game on a PC or in
  GameNative: the app tells Steam that the game is being played, only while it is in the foreground and there is a
  connection. A game going on with the same account on another device is left alone. Without an account, nothing is
  sent. The app keeps no counter of its own.
  *AC:* unit tests cover the messages and the connection (foreground and background, a lost connection, a refused key,
  another device); on the Thor, Steam confirms that game 250900 is being played, the hours on the account go up after a
  game, not while it is in the background, and achievements are still sent.
- **R-09 Launcher detection.** A launcher such as Cocoon can count play time.
  *AC:* on the main display, `IsaacActivity` is the resumed activity while playing (`dumpsys activity activities`), and
  the app has no activity on any other display.
- **R-10 CI.** On pull requests to `main` and on pushes to `main`, `features/**` and `hotfix/**`, a GitHub Actions
  workflow runs these checks: forbidden files, Java compilation and unit tests, the C unit tests that do not need the
  lifted headers, translator build and tests, and a check APK whose contents are listed and limited to `classes.dex`,
  `AndroidManifest.xml`, `resources.arsc`, `res/`, `assets/`, `META-INF/`, `lib/arm64-v8a/libisaac-1.9.7.22.so` and
  `lib/arm64-v8a/libopenal.so`. It also checks that every native method declared in Java is in the official library
  and that the Java classes and methods the native code looks up exist, and that every text of the app is used and is in the 5
  languages with the same values. The check APK has no `assets/panel/`, nothing in
  `classes.dex` that opens something on another display, plays with others or downloads mods, and no permission but `INTERNET` and `WAKE_LOCK`. These checks have tests of their own, on wrong cases.
  *AC:* the workflow passes on `main`, and a commit that adds a `.exe` or a `.dat`, a native method that the library does
  not have, or a text in one language only makes it fail.
- **R-11 Release.** Only on a tag `vX.Y.Z` with X ≥ 1, the same checks run, then the APK is signed with the project key
  (a repository secret) and `IsaacDroid-X.Y.Z.apk` is published with `SHA256SUMS.txt` in a GitHub release of this fork.
  The `release` branch, which shares no history with the code, is then the index of the releases, so that they are easy
  to find: a README links each GitHub release with its source commit, and `SHA256SUMS.txt` holds every APK's sum. No APK
  is in git: they are only in the GitHub releases.
  *AC:* tags v0.x do not trigger it, the APK published by the release verifies with `apksigner verify`, and after the
  release the `release` branch has a `release: vX.Y.Z` commit that links it and gives its sum.
- **R-12 Documentation.** README (English and French) with what it is, how to install and build it, what was removed,
  the credits (C-1) and a section on how AI was used.
  *AC:* every credit listed in NOTICE.md appears in the README.

- **R-13 A accepts, B goes back.** With a controller, in the app's menus and in the game's, by the letter on the button,
  wherever the pad has it. During a run each button shoots towards its own side. The layout is each pad's own, and there
  is no setting for it: Nintendo's pads have their A on the right, Xbox's have it at the bottom, and PlayStation's cross
  counts as an A at the bottom. An AYN console's setting is for its own pad only. Known limit: a pad that says it is an
  Xbox one (8BitDo's in X-input mode) is taken for one, and accepts with the button at the bottom.
  *AC:* unit tests cover which pad has which layout, in the menus and during a run; on the Thor, with its own pad in
  either layout, A accepts and B goes back in both menus, and shooting is the same as before in the four directions.
- **R-14 Saves in Steam Cloud.** If the player turns it on in *Steam account* (it is off at first), the three saves are the
  same on the device and in their Steam Cloud. They are compared before playing, for 15 seconds at most, and *Play* again
  starts without waiting; what is new on the device goes up on leaving the game. The progress of a save and its run always
  travel together. Where only one side has changed, it goes to the other. Where both have, the first time, or where
  secrets would be lost, the player chooses, and nothing moves until then. What is replaced is kept first. A damaged save,
  or one that is not as the game wrote it, does not go up, and a run of a newer version of the game is left where it is.
  On leaving the game a save has 30 seconds to go, and the menu says so meanwhile; *Play* waits for it, and *Play* again does
  not. What a cut leaves open in Steam is closed the next time. The device is kept awake only while a save travels, for 45
  seconds at most (`WAKE_LOCK`), and a network is looked for without a permission.
  *AC:* unit tests cover each of these cases, a transfer cut at each step and a save that changes while it is sent, and the
  native client is tried against a Steam of our own. With a real account, a save goes both ways between the Thor and a PC,
  a conflict asks, and no upload is left open. With the option off, or without an account or a network, nothing is sent
  and the saves are untouched.
- **R-15 A run that is cut is not lost.** The game only continues a run with the progress it was saved with. The native
  library puts both in their places together, and what a cut leaves at half is finished before the game opens and before
  anything is imported or put back. A run that the game cannot read comes back from its copy, and one that ended does
  not. There is no going back to an earlier run by hand: the menu has no button for it. Importing a save, or going back to
  earlier progress, sets the run in progress aside, and it comes back once if that progress does. The library is not taken
  without `Runs.java`.
  *AC:* unit tests cover a write cut at each step and at any moment, a damaged run, one thrown away, one that ended, and
  an import after a cut; on the Thor, a run goes on after the app is killed in the middle of it.
- **R-16 The player's name.** With a Steam account signed in, the game and the start menu show its profile name, as the
  official game does, never the name the account signs in with, which the app does not keep. Steam says it on the
  connection of R-08, and it is used from the next game on: nothing more is asked, and the start of the game does not wait.
  It reaches the game through `DUO_NET_NAME`, not through the `net*` natives (R-05). For the game, accents are dropped and
  the name is cut at 16 letters. Without an account, or while no name is known or none of its letters can be drawn, the
  player is "Isaac"; the menu says "Steam" while an account is signed in and its name is not known. Signing out forgets the name.
  *AC:* unit tests cover receiving, keeping and cleaning the name, and one that is missing or cannot be read does not stop
  the time played from counting; on the Thor, the second game shows the profile name, and "Isaac" after signing out.

### v1.1.0: building the native library
- **R-20 Identical native build.** `translator/` and `libisaac.so` are built from source with the documented inputs and
  versions, and the APK behaves like v1.0.0.
  *AC:* the device test list passes with the rebuilt library.
- **R-21 Native removal.** The native code of the removed features is removed: `duo_secure.c` if Steam does not need it,
  the panel part of `native_lua_state_duo.c`, unused `NativeBridge` natives and their tests. `duo_net.c` is split, not
  removed: statistics (achievements), clock and user stay, with the entry points that lead to them (`duo_net_interface`,
  `duo_net_boards`); rooms, packets and friends go, and with them the game's *Online* menu as far as it can be. The
  local daily run scores (`duo_board.c`) stay unless R-22 replaces them.
  *AC:* it builds without warnings that it did not have before, and the device test list passes.
- **R-22 Steam integration.** Data from the player's Steam account beyond sign-in and achievements, such as the daily
  run's leaderboards. To be specified before work starts: which data, read only or also sent, and what happens without
  an account.

### v1.2.0: controller
- **R-30 Stick dead zone.** For the controller, the extra dead zone added by Duo (`dz()`, 8000/32767 per axis, in
  `android/android_input.c`) is removed. The game's own dead zone stays.
  *AC:* with the stick at rest, Isaac does not move; a gentle push moves him slowly.
- **R-31 Vibration.** To be specified before work starts.

### Later, only on request
- Optional zoom like on the Switch (852x480 view, `ISAAC_NATIVE_FULLSCREEN_VIEW`), off by default.
- Internal rendering at 1920x1080 instead of 960x540.

## Device test list (each APK)
1. Launch from the launcher icon.
2. Play a run of a few rooms, with the controller and with touch.
3. Check the lower screen of the Thor: nothing of IsaacDroid on it. Touch it: the controller still drives the
   game, at the latest after a touch on the top screen.
4. Save and quit, reopen, then Continue.
5. Put the device to sleep during a run, wake it and play on.
6. No crash, ANR or fatal error in `adb logcat`.
