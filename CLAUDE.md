# Darkroom Timer

Offline f-stop enlarger timer (Kotlin, Jetpack Compose) controlling a Shelly Gen2+ plug over local Wi-Fi.
Package `cz.kubav.darkroomtimer`. Target phone: dedicated Xiaomi Mi 9.

## Hard rules
- Colors: only `#000000`, `#FF0000`, `#990000`, `#550000`. Filled = red with black text. No ripple, elevation, gradients, dynamic color or overscroll. Material is deliberately not a dependency.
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
- Look: 10 dp rounded outlines, joined tabs FOCUS / TEST STRIP / PRINT / DEV, START shows its time.
- Keypad: shows PREV and the range, SET repeats the value. No ±1 s / ±1 EV keys; fine-tuning belongs in PRINT. Base minimum is 0.3 s.
- Strip to PRINT takes two steps (tap a row, then USE ... IN PRINT): sets the time, offset 0, and the LINEAR or F-STOP mode of the test.
- SETTINGS is a button in the top row (tap or hold), plus the PLUG SETUP banner. TOOLS is gone; DODGE & BURN and SPLIT-GRADE need another place in phase 3.
- FIND PLUG replaces mDNS: it reads `/shelly` on the phone's own /24 Wi-Fi network, only when tapped, and never sends a command.
- Leaving a running test asks END TEST STRIP / STAY; ending switches the lamp off and goes to the chosen tab.
- FOCUS switches off on leaving the tab, opening SETTINGS and in `onPause` (`onStop` can come seconds late).
- CHECK PAPER blocks START until acknowledged.
- PLUG LED (RED) is on by default: dim red (brightness 10) for relay on and off, `PLUGS_UI` mode `switch`; off = mode `off`. Written only when it differs, then read back.
- STAY OFF AFTER POWER LOSS defaults to off because it writes to the plug; the README recommends it.
- One LINEAR / F-STOP switch and one time shared by PRINT and TEST STRIP; it drives − and + and the spacing of the strips. Switching keeps the time and folds the offset into it.
- Two separate steps: for − and + (0.1, 1 s or 1 to ⅛ stop) and between strips (0.5, 1, 2, 5 s or 1 to ⅛ stop).
- BASE of TEST STRIP opens a panel like PRINT; the main TEST STRIP screen keeps its table.
- AUTO test strip (`StripSequencer`): dark gap of 3, 5, 7, 10, 15 or 30 s, three beeps, only STOP, no pause (the user wants pause only in DEV). The next strip fires only after a confirmed end, never in the background; NOT_STARTED waits for START.
- DEV (`DevTimer`, independent of the plug): pie of 60 s filled with #550000, bright remaining time, play/pause in one button plus stop as pictograms, marks every 30 s and 60 s, end signal three times, runs on across tabs. Replaces part of TRAY TIMER.

## Status (2026-12-30): update after every phase
- Phases 1 and 2 are done, tested by unit tests and in an emulator.
- Confirmed by the user on a Pixel 10 Pro with the real plug (2026-12-29): connection, switching the enlarger, basic controls. Nothing more specific was reported.
- Phase 2 is on `feature/test-strip`, not merged to `main`: ask the user first.
- The user currently tests on a Pixel 10 Pro; the Mi 9 stays the target phone.
- Not verified by the user yet: Mi 9, fractional `toggle_after`, STOP and Wi-Fi loss mid-exposure on the real plug, a whole test strip, sounds, fog test, bright status bar during app launch.
- The first round of the user's test feedback is done (LED, holding − and +, FOCUS off, SETTINGS, LINEAR / F-STOP, BASE panel, leave dialog); checked in the emulator, not yet by the user.
- AUTO test strip and DEV are done too; checked in the emulator (sounds not audible there), not yet by the user. Next: fix what the user finds on the Pixel.
- Phase 3 (DODGE & BURN, SPLIT-GRADE) waits until the user asks.
- The user writes Czech; answer in Czech. The app and the docs stay in English.
