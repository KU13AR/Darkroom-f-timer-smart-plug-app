# RedStop (until 0.3.1 "Darkroom Timer")

Offline f-stop enlarger timer (Kotlin, Jetpack Compose) controlling a Shelly Gen2+ plug over local Wi-Fi.
Package `cz.kubav.darkroomtimer`: never rename it, nor the settings keys. Public repository: https://github.com/KU13AR/RedStop (renamed by the user on 2026-12-31). Target: any phone with Android 8.0 or newer; tested by the user on a Pixel 10 Pro with Android 17. Name no untested phone in the docs.

## Hard rules
- Colors: only `#000000`, `#FF0000`, `#C00000` (secondary text, outlines), `#800000` (disabled), `#550000` (never text: pressed, thin lines, DEV dial). Filled = red with black text, only for selected options, TURN OFF, FIND PLUG while unreachable and the emergency OFF; large actions are outlined (`ActionButton`). No ripple, elevation, gradients, dynamic color or overscroll. Only the launcher icon, also shown in ABOUT, has two reds of its own (`#C40000`, `#8C0000`, from the user's SVG). Material is deliberately not a dependency.
- No system UI leaks: no soft keyboard, TextField, Toast, Snackbar, AlertDialog, Dialog window or permission prompt. Use `DarkroomKeypad`, `DarkroomBanner`, `DarkroomDialog`, `DarkroomPicker`, drawn inside the main window.
- Volume keys are always consumed. Zero vibration (never use `combinedClickable`: it vibrates on long press).
- UI copy: concise English darkroom terms. Numbers use `Locale.ROOT` (decimal point).
- Offline: no cloud, analytics or Google services; `allowBackup=false`.
- minSdk 26, targetSdk 36. Never target 37 (local network permission prompt). compileSdk 37 is fine.
- Manual DI in `AppContainer`. No Hilt or Dagger.

## Shelly rules
- Private IPv4 only (loopback only in tests); no hostnames, redirects or proxies.
- START only after a fresh confirmed `output == false`; blocked while FOCUS is on.
- A test strip advances only after a confirmed exposure. STOP, doubt or a killed app ends it; results stay frozen until NEW, also with no finished strip.
- Never re-fire an exposure automatically. A lost START response = UNKNOWN: send OFF, verify, CHECK PAPER.
- STOP bypasses the mutex and cancels everything in flight.
- The plug's `toggle_after` ends the exposure; the phone only displays the countdown.
- `sent = target + relayOffsetMs / 1000`, 2 decimals, applied once per lamp firing (positive adds time).
- Block target < 0.3 s and sent < 0.1 s with a message; never clamp silently.
- Fractional `toggle_after` is an ASSUMPTION until the user confirms it on the real plug.

## Layout
- `core/` maths, formatting, IP and key rules; `plug/` clients; `engine/` exposure state machine. Keep `core/` and `engine/` pure Kotlin.
- `settings/`, `sound/`, `ui/`: Android side. Colors and components live in `ui/theme` and `ui/components`.
- `docs/GUIDE.md` is the user guide with screenshots in `docs/images` (540 x 1110, from the emulator against a simulated plug); README has the feature list. Update both, their Czech versions (`README.cs.md`, `docs/GUIDE.cs.md`) and the affected screenshots when the UI changes. Screenshots: phone 1080x2220 at 420 dpi, tablet 1920x1200 at 240 dpi.

## Phases (stop for user review after each)
1. Theme, plug clients, PRINT, FOCUS, LINEAR MODE, sounds, keys, settings
2. TEST STRIP
3. DODGE & BURN, SPLIT-GRADE
4. TRAY TIMER, presets, Digest Auth, RED NIGHT, protocol test

## Definition of done
- `gradlew assembleDebug testDebugUnitTest lintDebug` passes.
- Search for forbidden items and colors outside the palette.
- Unfinished features are hidden, not stubbed.
- Commit locally, do not push. Report the APK path, manual tests and what is unverified.
- Never claim real-plug behaviour was tested unless the user confirmed it.

## Traps already hit
- Nothing in the window may take key focus: Android otherwise swallows the first ENTER after a touch, so STOP is lost. Check on a device: tap START, then press ENTER once.
- USE, SET and DONE sit where START appears next. Every screen change must call `lockStart()`, or a double tap lights the lamp.
- Two instances of the activity can overlap (after an update): the old `onStop` came 3 s after the new `onStart` and stopped the polling. `AppContainer.setForeground` therefore counts.
- The main button stays in the same place in every mode, and banners never cover it or the time. Exception (user decision 2026-12-31): in TEST it is 92 dp high above a 72 dp END / NEW button with a 16 dp gap; it still overlaps the others.
- "App not installed" on the Lenovo had no certain cause: Play Protect took the app for unknown and prepared a scan, then the session was abandoned; the account is probably supervised (Family Link). The APK was fine; `adb install` worked, but it installs for all users of the device (add `--user 0`).
- Android shows a bright "Viewing full screen" panel on the very first launch. It cannot be suppressed; README covers it.

## Spec and decisions
`docs/SPEC.md` is the user's original brief: read the relevant section before starting a phase. Where it differs from the list below, the list wins.
- No USB keypad for now: everything must work by touch alone. Hardware keys stay supported, but the "ENTER = START / STOP" hint is gone.
- UI says STOP with fractions (−½), never EV or decimals of a stop.
- Look: 10 dp rounded outlines, four equal tabs FOCUS / TEST / PRINT / DEV, START shows its time. START has a 3 dp outline; STOP 6 dp, larger text and a square.
- Keypad: shows PREV and the range (in PRINT and TEST on two large lines), SET repeats the value. No ±1 s / ±1 EV keys; fine-tuning belongs in PRINT. Base minimum is 0.3 s.
- Strip to PRINT takes two steps (tap a row, then USE ... IN PRINT): sets the time, offset 0, and the LINEAR or F-STOP mode of the test.
- SETTINGS is a button with a gear in the top row (tap or hold; 52 dp high, 44 short, 60 wide; only the gear when the row is under 370 dp), plus the PLUG SETUP banner. TOOLS is gone; DODGE & BURN and SPLIT-GRADE need another place in phase 3.
- Supported plugs: Gen2+ with `switch:0`; the table is in GUIDE. No Switch component (404, e.g. Plug PM Gen3) = NO RELAY. Wi-Fi only: Bluetooth was discussed on 2026-12-31 and left as an idea. The open access point of a plug goes off after 15 minutes (Shelly); whether one with a password stays on is not confirmed.
- FIND PLUG replaces mDNS: it reads `/shelly` on the phone's own /24 Wi-Fi network, only when tapped, and never sends a command.
- Leaving a running test asks END TEST STRIP / STAY; ending switches the lamp off and goes to the chosen tab.
- The app always opens on FOCUS (user decision 2026-12-31); the tab is not stored. After a return from another app or the lock screen it stays, and also while an exposure, test strip or DEV is running.
- FOCUS switches off on leaving the tab, opening SETTINGS and in `onPause` (`onStop` can come seconds late).
- CHECK PAPER blocks START until acknowledged.
- STOP FAILED: OFF counts as confirmed when `GetStatus` says so, even if the answer to OFF was lost. 3 quick attempts (0.8 s timeouts, 2.9 s in all), then patient ones (normal timeouts, 1 s pause), at once on resume and when Wi-Fi returns. LIGHT IS OFF leaves the screen with `offPending`: no polling, no START or FOCUS until confirmed. START is locked for 2 s after the screen closes, because OFF sits in its place. The last 5 events are in DIAGNOSTICS.
- No "exposure + 2 s" safety timer: the plug already ends every exposure (user agreed 2026-12-30). Whether a plain OFF cancels a pending `toggle_after` is NOT documented by Shelly; the user has a test script, result pending.
- PLUG LED (RED) is on by default: dim red (brightness 10) for relay on and off, `PLUGS_UI` mode `switch`; off = mode `off`. Written only when it differs, then read back.
- STAY OFF AFTER POWER LOSS is on for new installs only; an existing install keeps its value.
- One LINEAR / F-STOP switch and one time shared by PRINT and TEST STRIP; it drives − and + and the spacing of the strips. Switching keeps the time and folds the offset into it.
- Two separate steps: for − and + (0.1, 1 s or 1 to ⅛ stop) and between strips (0.5, 1, 2, 5 s or 1 to ⅛ stop).
- LINEAR step between strips: BASE (`stepIsBase`, follows the base time, default for new installs), 1 s, 2 s, SET (0.3 to 60 s, one decimal). `stepIsBase` defaults to false in the class because saved tests omit defaults. This replaces 0.5 / 1 / 2 / 5 s.
- BASE IS: STRIP 1 left, middle right. In LINEAR the middle is disabled and STRIP 1 used while the shortest strip would be below 0.3 s (`StripSetup.middleFits`); the stored `anchor` is kept and comes back. F-STOP never moves by itself.
- BASE of TEST STRIP opens a panel like PRINT; the main TEST STRIP screen keeps its table.
- TEST STRIP takes 2 to 10 strips (`StepSlider`, default 5). An even count has no middle: BASE goes to strip count / 2 + 1 (`StripSetup.middleStrip`). A table that does not fit scrolls, follows the current strip and shows half a row at the edge; the time keeps at least 80 dp. The triangles on BASE and the setup box mean "opens an editor"; only on this screen.
- AUTO test strip (`StripSequencer`): dark gap of 3, 5, 7, 10, 15 or 30 s, three beeps, only STOP, no pause. STOP is `StripSequencer.stop()` in both modes and always leads to NEW; END is offered only while a test waits for START. NEW is ignored for 0.6 s after a test was ended. The next strip fires only after a confirmed end, never in the background; NOT_STARTED waits for START.
- DEV (`DevTimer`, independent of the plug): one turn of the dial is the whole time, marks at full minutes (over 10 min long ones only every 5 min), 0:01 to 60:00, steps 1, 5, 10, 30 s, no pause (removed at the user's request). One tap or key press starts, the next one stops (user decision 2026-12-30: hands are busy; no hold, no double tap, no vibration). `DevTimer.press` ignores everything 0.6 s after a start, stop or end. STOPPED AT keeps the elapsed time. REPEAT (`devRepeat`, saved) restarts the interval, counted from the first start; switched off, the current round is the last. Signals every 30 s and 60 s, one end signal (`DEV_ROUND`) after a round that continues, three (`DEV_END`) at the real end; DONE and STOPPED AT stay until the next start or time change, runs on across tabs. Replaces part of TRAY TIMER.
- Brightness: window override only, reapplied on resume and focus. Measured on an Android 17 emulator: it reaches the display service unchanged with adaptive brightness on and off. If a phone still ignores it, the cause is in Android; no workaround.
- ABOUT: version, "Made for the darkroom community by KU13AR.", "License: GPL-3.0. No warranty.", GitHub link as CONTACT (never the e-mail: the repository is public), diagnostics without IP and Wi-Fi name. Copying goes through a red panel, because Android 13+ then shows a bright one. Details of the last real plug are cached (`SeenPlug`), cleared when the IP changes, never taken from the simulated plug.
- Version is in `app/build.gradle.kts`: raise `versionName` and `versionCode` with every release, add the version to `CHANGELOG.md` and to the Download table in README. The APK goes to GitHub Releases as `RedStop-<version>.apk`, tag `v<version>`, never into git. Public APKs are signed with the user's own key (since 0.4.0-beta): build `assembleRelease`, then the user runs `apksigner sign` with `~/RedStop-key/redstop.jks`, alias `redstop`, and types the password. Never ask for the password, never store it, and never publish a debug-signed APK. A debug build cannot be installed over a public one. License GPL-3.0-or-later, copyright KU13AR. Third-party licenses are listed in README: update the table when a dependency changes.

## Status (2026-12-30): update after every phase
- Phases 1 and 2 are done, tested by unit tests and in an emulator.
- Confirmed by the user on a Pixel 10 Pro with the real plug (2026-12-29): connection, switching the enlarger, basic controls. Nothing more specific was reported.
- 0.2.0 tried by the user on 2026-12-30: "test ok", more tuning to come. No details given, so the list of unverified items below still stands.
- Phase 2 is on `feature/test-strip`, not merged to `main`: ask the user first.
- The user tests on a Pixel 10 Pro (Android 17).
- Not verified by the user yet: fractional `toggle_after`, STOP and Wi-Fi loss mid-exposure on the real plug, a whole test strip, sounds, fog test, bright status bar during app launch.
- The first round of the user's test feedback is done (LED, holding − and +, FOCUS off, SETTINGS, LINEAR / F-STOP, BASE panel, leave dialog); checked in the emulator, not yet by the user.
- Version 0.2.0 (brightness, lighter reds, outlined buttons, equal tabs, DEV without pause, ABOUT, diagnostics, license) is done and checked in the emulator, also at 360 x 740 dp. The adaptive brightness problem on the Pixel is still open: `dumpsys display` from the phone is needed.
- AUTO test strip and DEV are done too; checked in the emulator (sounds not audible there), not yet by the user. Next: fix what the user finds on the Pixel.
- Version 0.3.0 (STOP FAILED fix, DEV with one tap and REPEAT, 2 to 10 strips, ABOUT texts) is done, checked with unit tests and in the emulator at 360 x 740 dp against a simulated plug; not yet by the user. Still open: the user's test whether OFF cancels `toggle_after` on the real plug.
- Version 0.3.1-beta (2026-12-31, the first one the user calls a valid beta): STOP leads to NEW in MANUAL and AUTO, large END / NEW, single round signal in DEV, scroll to DARK PAUSE, two-line PREV and RANGE. Checked with unit tests and in the emulator, not yet by the user.
- Version 0.4.0-beta (2026-12-31): name RedStop, new icon, step BASE and SET, setup screen without a title so that everything fits on a Pixel 10 Pro. Checked with unit tests and in the emulator, not yet by the user.
- 0.4.0-beta tried by the user on 2026-12-31 with a bulb on the real plug: "test OK, everything works". Single items were not named.
- The signed 0.4.0-beta APK was installed by the user on the Pixel 10 Pro on 2026-12-31: "works, controlling the enlarger is OK". Single items were not named; the Wi-Fi of the plug is still untested.
- Confirmed by the user on the real plug on 2026-12-31: a whole AUTO test strip, and Wi-Fi loss during an exposure (the plug ends it in time). Constant fraction errors are accepted: strip and print use the same plug. The red screen was not fog tested; the phone lies aside.
- 0.4.0-beta was checked on Android 8, 12, 15 and 17 in emulators. Version 0.4.1-beta: `fit(normal, short)` shrinks controls when less than 700 dp of height is available (`LocalShortScreen`), because the time in PRINT was unreadable at 360 x 640 dp. Check 1080x1920 at 480 dpi after every layout change. 0.4.0-beta was never published as an APK.
- The signed 0.4.1-beta was installed over 0.4.0-beta by the user on the Pixel 10 Pro on 2026-12-31: "works ok". Single items were not named.
- Version 0.5.0-beta (2026-12-31): tablets. `ScreenFit` decides: `smallestScreenWidthDp` under 600 = phone, unchanged and locked upright (`allowRotation` in `MainActivity`; the manifest stays `portrait`). Tablet upright = phone layout scaled through `LocalDensity`. Tablet in landscape = `LocalWide`, drawn for 1200 x 800 dp and scaled (also check 1024 x 600 and 1024 x 768 dp): `WidePanes` (680 : 520), main button 200 dp high at the bottom left, the same place on every screen including SET, DONE and OFF; END / NEW below the table on the right; banners only on the right. Wide code is in `ui/WideScreen.kt` and `ui/components/Wide.kt`; shared composables take `fit(normal, short, wide)`. User decisions: variant A, no left-handed option, no landscape on phones.
- The signed 0.5.0-beta was installed by the user on the Pixel 10 Pro on 2026-12-31: "works OK on the phone". Single items were not named. Next: a real tablet (Lenovo), then the release.
- 0.5.0-beta was checked in emulators as a tablet with Android 8 and 17, with rotation during PRINT, an AUTO test and DEV. Phone screens were compared with 0.4.1-beta and are identical. Not tried on a real tablet; LCD screens leak light, so a fog test is needed.
- 0.5.0-beta on a Lenovo TB128XU (Android 13, LCD) with the real plug, by the user on 2026-12-31: connection, turning, controls and layout OK. Phone and tablet connected at once stay in step. No fog test there. A blue bar at the bottom edge is the system gesture bar after a swipe; user decision: only a note in the guide. 0.5.0-beta is not published, 0.5.1 replaces it.
- Version 0.5.1-beta (2026-12-31): SETTINGS with a gear, DEV 0:01 to 60:00, "Device" in DIAGNOSTICS. Checked with unit tests, in an Android 17 emulator, and by the user on the Pixel 10 Pro and the Lenovo TB128XU ("all OK"), dry, without paper. `README.cs.md` and `docs/GUIDE.cs.md` are the Czech versions: update them together with the English ones (app, screenshots and changelog stay English).
- 1.0.0 waits (user decision 2026-12-31) for a real printing session with paper, a fog test, and the check that the lamp stays dark after STOP until the original time is over.
- Landscape on phones: discussed on 2026-12-31, left as an idea for 0.6.0 (a ROTATE SCREEN setting, off by default, with a layout of its own).
- 0.5.1-beta was published on GitHub on 2026-12-31 (tag `v0.5.1-beta`); the download was compared with the signed APK and is identical.
- Version 0.6.0-beta (2027-01-01): NEW PRINT SIZE, the new time for another print size or aperture. Design, formula and sources are in `docs/NEW-SIZE.md`, the maths in `core/NewSize.kt`, the screens in `ui/NewSizeScreen.kt`. Checked with unit tests and in an Android 17 emulator. The first signed APK was tried by the user on 2027-01-01: "looks good", single items were not named; not with a real print yet. After that NEW SIZE was renamed to NEW PRINT SIZE at the wish of the user, with a larger button in two lines on the keypad (files and code keep the name NewSize); the signed APK of this build was tried by the user on 2027-01-01: "everything works", single items were not named. Triangles (`opens = true`) now mark every button of NEW PRINT SIZE that opens another screen, not only the ones in TEST.
- Phase 3 (DODGE & BURN, SPLIT-GRADE) waits until the user asks.
- The user writes Czech; answer in Czech. The app and the docs stay in English.
