# Darkroom Timer

Offline f-stop enlarger timer (Kotlin, Jetpack Compose) controlling a Shelly Gen2+ plug over local Wi-Fi.
Package `cz.kubav.darkroomtimer`. Target phone: dedicated Xiaomi Mi 9.

## Hard rules
- Colors: only `#000000`, `#FF0000`, `#C00000` (secondary text, outlines), `#800000` (disabled), `#550000` (never text: pressed, thin lines, DEV dial). Filled = red with black text, only for selected options, TURN OFF, FIND PLUG while unreachable and the emergency OFF; large actions are outlined (`ActionButton`). No ripple, elevation, gradients, dynamic color or overscroll. Material is deliberately not a dependency.
- No system UI leaks: no soft keyboard, TextField, Toast, Snackbar, AlertDialog, Dialog window or permission prompt. Use `DarkroomKeypad`, `DarkroomBanner`, `DarkroomDialog`, `DarkroomPicker`, drawn inside the main window.
- Volume keys are always consumed. Zero vibration (never use `combinedClickable`: it vibrates on long press).
- UI copy: concise English darkroom terms. Numbers use `Locale.ROOT` (decimal point).
- Offline: no cloud, analytics or Google services; `allowBackup=false`.
- minSdk 26, targetSdk 36. Never target 37 (local network permission prompt). compileSdk 37 is fine.
- Manual DI in `AppContainer`. No Hilt or Dagger.

## Shelly rules
- Private IPv4 only (loopback only in tests); no hostnames, redirects or proxies.
- START only after a fresh confirmed `output == false`; blocked while FOCUS is on.
- A test strip advances only after a confirmed exposure. STOP, doubt or a killed app ends it; results stay frozen until NEW TEST.
- Never re-fire an exposure automatically. A lost START response = UNKNOWN: send OFF, verify, CHECK PAPER.
- STOP bypasses the mutex and cancels everything in flight.
- The plug's `toggle_after` ends the exposure; the phone only displays the countdown.
- `sent = target + relayOffsetMs / 1000`, 2 decimals, applied once per lamp firing (positive adds time).
- Block target < 0.3 s and sent < 0.1 s with a message; never clamp silently.
- Fractional `toggle_after` is an ASSUMPTION until the user confirms it on the real plug.

## Layout
- `core/` maths, formatting, IP and key rules; `plug/` clients; `engine/` exposure state machine. Keep `core/` and `engine/` pure Kotlin.
- `settings/`, `sound/`, `ui/`: Android side. Colors and components live in `ui/theme` and `ui/components`.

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
- The main button stays in the same place in every mode, and banners never cover it or the time.
- Android shows a bright "Viewing full screen" panel on the very first launch. It cannot be suppressed; README covers it.

## Spec and decisions
`docs/SPEC.md` is the user's original brief: read the relevant section before starting a phase. Where it differs from the list below, the list wins.
- No USB keypad for now: everything must work by touch alone. Hardware keys stay supported, but the "ENTER = START / STOP" hint is gone.
- UI says STOP with fractions (−½), never EV or decimals of a stop.
- Look: 10 dp rounded outlines, four equal tabs FOCUS / TEST / PRINT / DEV, START shows its time. START has a 3 dp outline; STOP 6 dp, larger text and a square.
- Keypad: shows PREV and the range, SET repeats the value. No ±1 s / ±1 EV keys; fine-tuning belongs in PRINT. Base minimum is 0.3 s.
- Strip to PRINT takes two steps (tap a row, then USE ... IN PRINT): sets the time, offset 0, and the LINEAR or F-STOP mode of the test.
- SETTINGS is a button in the top row (tap or hold), plus the PLUG SETUP banner. TOOLS is gone; DODGE & BURN and SPLIT-GRADE need another place in phase 3.
- FIND PLUG replaces mDNS: it reads `/shelly` on the phone's own /24 Wi-Fi network, only when tapped, and never sends a command.
- Leaving a running test asks END TEST STRIP / STAY; ending switches the lamp off and goes to the chosen tab.
- FOCUS switches off on leaving the tab, opening SETTINGS and in `onPause` (`onStop` can come seconds late).
- CHECK PAPER blocks START until acknowledged.
- PLUG LED (RED) is on by default: dim red (brightness 10) for relay on and off, `PLUGS_UI` mode `switch`; off = mode `off`. Written only when it differs, then read back.
- STAY OFF AFTER POWER LOSS is on for new installs only; an existing install keeps its value.
- One LINEAR / F-STOP switch and one time shared by PRINT and TEST STRIP; it drives − and + and the spacing of the strips. Switching keeps the time and folds the offset into it.
- Two separate steps: for − and + (0.1, 1 s or 1 to ⅛ stop) and between strips (0.5, 1, 2, 5 s or 1 to ⅛ stop).
- BASE of TEST STRIP opens a panel like PRINT; the main TEST STRIP screen keeps its table.
- AUTO test strip (`StripSequencer`): dark gap of 3, 5, 7, 10, 15 or 30 s, three beeps, only STOP, no pause. The next strip fires only after a confirmed end, never in the background; NOT_STARTED waits for START.
- DEV (`DevTimer`, independent of the plug): one turn of the dial is the whole time, marks at full minutes, no pause (removed at the user's request). Tap or key starts, holding 0.7 s stops (`pressDev`/`releaseDev`, shared by finger and keys). Signals every 30 s and 60 s, end signal three times, DONE stays until the next start or time change, runs on across tabs. Replaces part of TRAY TIMER.
- Brightness: window override only, reapplied on resume and focus. Measured on an Android 17 emulator: it reaches the display service unchanged with adaptive brightness on and off. If a phone still ignores it, the cause is in Android; no workaround.
- ABOUT: version, GitHub link as CONTACT (never the e-mail: the repository is public), diagnostics without IP and Wi-Fi name. Copying goes through a red panel, because Android 13+ then shows a bright one. Details of the last real plug are cached (`SeenPlug`), cleared when the IP changes, never taken from the simulated plug.
- Version is in `app/build.gradle.kts`: raise `versionName` and `versionCode` with every release. License GPL-3.0-or-later, copyright KU13AR.

## Status (2026-12-30): update after every phase
- Phases 1 and 2 are done, tested by unit tests and in an emulator.
- Confirmed by the user on a Pixel 10 Pro with the real plug (2026-12-29): connection, switching the enlarger, basic controls. Nothing more specific was reported.
- 0.2.0 tried by the user on 2026-12-30: "test ok", more tuning to come. No details given, so the list of unverified items below still stands.
- Phase 2 is on `feature/test-strip`, not merged to `main`: ask the user first.
- The user currently tests on a Pixel 10 Pro; the Mi 9 stays the target phone.
- Not verified by the user yet: Mi 9, fractional `toggle_after`, STOP and Wi-Fi loss mid-exposure on the real plug, a whole test strip, sounds, fog test, bright status bar during app launch.
- The first round of the user's test feedback is done (LED, holding − and +, FOCUS off, SETTINGS, LINEAR / F-STOP, BASE panel, leave dialog); checked in the emulator, not yet by the user.
- Version 0.2.0 (brightness, lighter reds, outlined buttons, equal tabs, DEV without pause, ABOUT, diagnostics, license) is done and checked in the emulator, also at 360 x 740 dp. The adaptive brightness problem on the Pixel is still open: `dumpsys display` from the phone is needed.
- AUTO test strip and DEV are done too; checked in the emulator (sounds not audible there), not yet by the user. Next: fix what the user finds on the Pixel.
- Phase 3 (DODGE & BURN, SPLIT-GRADE) waits until the user asks.
- The user writes Czech; answer in Czech. The app and the docs stay in English.
