You are building a native, fully offline Android app in Kotlin + Jetpack Compose (Android Studio project): a minimal, darkroom-safe f-stop enlarger timer that controls a Shelly Gen2/Gen3/Gen4 smart plug over local Wi-Fi.

Before writing code, inspect the existing Android Studio project (Gradle Kotlin DSL, SDK versions, package name). If there is no Android project in the folder, stop and tell me. Otherwise ask no unnecessary questions: use the concrete defaults below, work strictly in phases, and stop after each phase for my review on the device.

============================================================
1. TARGET DEVICE AND NON-NEGOTIABLE CONSTRAINTS
============================================================

DEVICE AND BUILD
- Target phone: dedicated, factory-reset Xiaomi Mi 9 (6.39" AMOLED, 1080x2340, waterdrop notch, MIUI, no Google account, no lock screen).
- minSdk 26, targetSdk 36. Do NOT target 37: it would require the ACCESS_LOCAL_NETWORK runtime permission and its bright system prompt.
- Portrait only. On API 28+ use layoutInDisplayCutoutMode = shortEdges, with pure #000000 behind the notch and content padded clear of it.
- 100% local: no cloud, account, analytics, Google Play Services, Firebase or internet requirement. Must sideload as a standalone APK. android:allowBackup="false".

COLORS (no exceptions, including dialogs, sheets, keypads, press states and splash)
- Background: #000000.
- Primary foreground and active fill: #FF0000.
- Secondary borders and labels: #990000 and #550000.
- Active filled buttons and tabs: #FF0000 fill with #000000 text.
- No white, grey, blue, green, orange, pink or purple. No gradients, glow, shadows, elevation tints or Material You dynamic colors.
- Replace the Material3 ripple with a flat #550000 press state or none. Disable overscroll effects. The splash screen is pure #000000.

NO SYSTEM UI LEAKS (critical for paper safety)
- Never open the Android soft keyboard. Build a reusable Compose DarkroomKeypad: digits 0-9, decimal point, backspace, clear, confirm. Confirm is enabled only for valid input (IPv4 = 4 octets 0-255; numeric ranges enforced).
- Set android:windowSoftInputMode="stateAlwaysHidden|adjustNothing". Never auto-focus an input. Do not use TextField or BasicTextField.
- Never use system Toast, Snackbar, AlertDialog, NumberPicker or an unstyled DropdownMenu. Build DarkroomBanner, DarkroomDialog and DarkroomPicker instead.
- Always consume KEYCODE_VOLUME_UP and KEYCODE_VOLUME_DOWN, even when they are not mapped to an action, so the system volume panel never appears.
- Never request an OS permission automatically. If one ever becomes unavoidable, it may be triggered only from Settings, behind a red warning.
- Name presets and dodge/burn steps with codes (P01, D1, B1), so text input is never needed while printing.

ERGONOMICS
- Immersive fullscreen (status and navigation bars hidden) and FLAG_KEEP_SCREEN_ON.
- Per-app brightness through window.attributes.screenBrightness, clamped to 0.01f-1.0f. Default 0.10f.
- Zero vibration: never use performHapticFeedback or Vibrator.
- Clean bold sans-serif font with tabular figures (fontFeatureSettings = "tnum").
- Format all numbers with Locale.ROOT, so the decimal separator is always "." even on a Czech phone.
- Huge touch targets.

LANGUAGE
- All UI copy is concise English in standard darkroom terminology: f-stop, base, offset, step, test strip, dodge, burn, split-grade, soft/hard, developer, stop bath, fixer, wash, agitation.
- If a Czech layout mockup is attached, follow it for layout, spacing, proportions and colors ONLY. Use the English strings from this document.
- No unrequested icons, logos, marketing copy or extra menus.

LIGHT SOURCE
- Meopta Opemus, original opal tungsten lamp, 150 W, mains voltage, switched directly by the plug, with a milk-glass diffuser. Normal working aperture is f/8. Treat it as any standard enlarger timer would.
- No mains-voltage monitoring, lamp-wattage settings, short-exposure warnings or aperture advice.

============================================================
2. SMART PLUG INTEGRATION (SHELLY GEN2+ LOCAL RPC)
============================================================

PLUG
- Primary target: Shelly Plug M Gen3 (relay id 0, default AP address 192.168.33.1, HTTP port 80). Other Gen2+ plugs with the same RPC interface should also work. Accept a plug by gen >= 2 and the presence of switch:0, never by its model string.
- Reject Gen1 cleanly with "BAD GEN1".

ARCHITECTURE
- Interface EnlargerPlugClient with two implementations:
  1. ShellyRpcPlugClient (OkHttp, local HTTP).
  2. FakeEnlargerPlugClient (simulated relay, configurable latency and failures).
- network_security_config.xml: <base-config cleartextTrafficPermitted="true">, because the domain matcher does not support IP ranges. In code, send requests ONLY to 192.168.0.0/16, 10.0.0.0/8, 172.16.0.0/12, or 127.0.0.1 for tests. Reject public IPs and hostnames.
- Bind plug traffic to the Wi-Fi network even when that Wi-Fi has no internet (ConnectivityManager network request with TRANSPORT_WIFI and without the INTERNET capability). Do not bind loopback test traffic.

RPC CALLS
- Exposure:   POST /rpc/Switch.Set       {"id":0,"on":true,"toggle_after":<seconds>}
- Focus on:   POST /rpc/Switch.Set       {"id":0,"on":true,"toggle_after":<focus timeout>}
- Off / stop: POST /rpc/Switch.Set       {"id":0,"on":false}
  Switch.Set returns only {"was_on": <bool>}, not the full status.
- Status:     GET  /rpc/Switch.GetStatus?id=0
  Use output, apower (optional) and timer_duration (present while a timer runs). There is no timer_remaining or timer_source here. Never compare timer_started_at with the phone clock.
- Identity:   GET  /rpc/Shelly.GetDeviceInfo (works without login). Check gen and auth_en first.
- Config:     GET  /rpc/Switch.GetConfig?id=0, POST /rpc/Switch.SetConfig
- LED:        GET  /rpc/PLUGS_UI.GetConfig, POST /rpc/PLUGS_UI.SetConfig
- Verify request and response shapes against the official Shelly Gen2+ documentation.

ON CONNECT
- If auth_en is true, show "AUTH ERROR" until Digest Auth exists (Phase 4).
- Read Switch.GetConfig. If auto_on or auto_off is true, show "AUTO TIMER ON", block START and FOCUS, and offer one button that disables both.
- If output is already true, show "ENLARGER ON" and block START until it is switched off.

START RULES
- START requires a fresh, confirmed output == false. It is blocked while FOCUS is on.
- Every strip, burn and split-grade channel also waits for confirmed OFF.
- If the exposure response says was_on == true, the exposure is invalid: send OFF and show "CHECK PAPER".
- Set retryOnConnectionFailure(false). Never retry an exposure command automatically. The only exception is a 401 challenge, where the command was not executed.
- If START times out or fails after sending, the lamp may have fired: set state UNKNOWN, send OFF, verify output == false and show "CHECK PAPER". Never resume or re-fire on its own.

STOP RULES
- STOP has absolute priority. It bypasses the command mutex, cancels the in-flight call and any queued START, and sends OFF immediately.
- STOP uses an 800 ms call timeout. Try 3 times, 150 ms apart. If still unconfirmed, show "STOP FAILED" (within 3 s) with a large emergency OFF button, and keep retrying OFF in the background until output == false.

OTHER COMMANDS
- Serialize them through a coroutine Mutex. START and STOP outrank polling; pressing START cancels any idle poll.
- OkHttp timeouts except STOP: connect 1500 ms, read 2000 ms, write 1500 ms, call 3000 ms.
- Never toggle the relay rapidly (rated for 10,000 cycles).
- Idle polling: Switch.GetStatus every 3000 ms, foreground only.

DURING AN EXPOSURE
- The plug's toggle_after decides the real end. The phone only displays the countdown, driven by SystemClock.elapsedRealtime() and started when the START response arrives.
- For exposures >= 1.5 s, read status 500 ms after start and check output and timer_duration. Skip this read for shorter exposures.
- For exposures >= 4 s, read apower 2 s after start. If it is present and below 50 W, show the non-blocking notice "BULB CHECK". Never abort the exposure because of it.
- Read status 250 ms after the expected end. If output is still true, read again after 500 ms. If it is still true, send OFF and show "CHECK PAPER".
- If Wi-Fi drops, keep the countdown and sounds running, because the plug switches off by itself. Show "PLUG OFFLINE", then hold "VERIFY PLUG" at the end until output == false is confirmed.

TIMING
- sentToggleAfter = targetSeconds + relayOffsetMs / 1000.0, rounded to 2 decimals in JSON (e.g. 14.14).
- relayOffsetMs: -500 to +500 ms, default 0. Positive adds time, negative subtracts it. Apply it once per lamp firing, including each strip delta.
- relayOffsetMs is optional. The app must be fully usable without calibration and must never prompt for it. timer_duration only echoes the requested value, so never present it as a measurement of real light time.
- Block any exposure or strip delta below 0.3 s, or any sent value below 0.1 s, with a clear message. Never clamp silently. Keep both limits as named constants.
- Display: 2 decimals below 1.0 s (0.71 s), otherwise 1 decimal (14.1 s). Compute internally in Double.
- The Shelly documentation gives toggle_after as a number of seconds but does not guarantee fractional resolution or a minimum. Treat fractional timing as an assumption until I confirm it on the real plug.

PLUG LED AND POWER LOSS
- Check PLUGS_UI.GetConfig before writing, and fail gracefully if it is unsupported.
- LED off: {"config":{"leds":{"mode":"off"}}}
- Power-loss safety: Switch.SetConfig {"id":0,"config":{"initial_state":"off"}}
- RED NIGHT (Phase 4): dim red LED. Confirm the schema from GetConfig. RGB and brightness use 0-100, not 0-255.

DIGEST AUTH (Phase 4)
- RFC 7616 with SHA-256, not MD5. Username "admin".
- Parse realm, nonce, qop, algorithm and stale from the WWW-Authenticate header. Support quoted and unquoted values and base64 nonces. Do not hardcode the realm.
- Random cnonce, 8-hex-digit nc. Retry once when stale=true.
- Enter the password through a custom red alphanumeric sheet, never the system keyboard. Store it in DataStore as plaintext, with a code comment that this is acceptable only for a dedicated offline phone.

DISCOVERY (Phase 4)
- mDNS: browse _shelly._tcp and list only Gen2+ devices, based on TXT records.

============================================================
3. FEATURES (ALL LOCAL, NO PAYWALL)
============================================================

1. PRINT: F-STOP TIMER (default mode)
- exposureSeconds = baseSeconds * 2^(offsetStops)
- Example: BASE 10.0 s, +½ STOP -> shown as 14.1 s, sent as 14.14.
- Steps: ½, ⅓, ¼, ⅛ stop. Store offsets as Int in 1/24 stop (½=12, ⅓=8, ¼=6, ⅛=3), so there is no drift.
- Show fractions in lowest terms with Unicode glyphs. Where no glyph exists, use text such as "+7/12". Use "+½ STOP", "+1½ STOPS", "0 STOPS".
- BASE range 0.3-600.0 s, offset limited to ±5 stops, total exposure to 900 s.
- LINEAR MODE (direct ±0.1 s and ±1.0 s), selectable in TOOLS.
- Optional 4 s audible count-in before the lamp switches on, default OFF. STOP cancels it.
- START becomes STOP during count-in and exposure.

2. FOCUS
- Clear ON/OFF toggle. When on: solid #FF0000 fill and "ENLARGER ON".
- Safety auto-off run by the plug: default 300 s, options 60-600 s. There is no continuous option.

3. TEST STRIP (Phase 2)
- 3, 5 or 7 strips, spaced by ½, ⅓, ¼ or ⅛ stop.
- Default anchor: centered on BASE (5 strips at ½ stop = −1, −½, 0, +½, +1). Toggle: upward from BASE (0, +½, +1, +1½, +2).
- Cumulative (cover-card) mode, default: strip 1 fires its full target, every later strip fires only target[i] - target[i-1]. Show both the cumulative target and the next delta.
- Separate mode: every strip fires its full target.
- START, or a mapped key, fires the next strip, then the app pauses. Example at BASE 10.0 s, ½ stop, centered: "READY: STRIP 3/5 · DELTA 2.9 s".
- STOP ends the sequence. It must be restarted from strip 1.
- Tapping a strip row sets its cumulative target as BASE in PRINT and resets the offset to 0.

4. DODGE & BURN (Phase 3)
- Ordered list of coded steps (D1, D2, B1, B2), edited with DarkroomKeypad.
- Dodge (lamp stays on): start and end time within the base exposure, or stops removed: dodgeSeconds = baseSeconds * (1 - 2^(-stop)). Reject overlaps. Warning cue 2 s before each start and end, plus distinct start and end beeps.
- Burn (after the base exposure, with a CONTINUE prompt): seconds or stops added: burnSeconds = baseSeconds * (2^stop - 1).

5. SPLIT-GRADE (Phase 3)
- Two channels, Soft (00) and Hard (5), each with its own BASE, OFFSET, optional test strip and optional dodge/burn list.
- Order 00 -> 5 by default, or 5 -> 00. Between channels show a full-width prompt: "CHANGE FILTER" / "CONTINUE".

6. TRAY TIMER (Phase 4)
- Independent of the plug; works while it is offline.
- Editable stages: DEVELOPER 120 s, STOP BATH 30 s, FIXER 300 s, WASH 600 s.
- Optional agitation beep (off, 10, 15, 30 s) and distinct stage-transition tones.

7. SOUND AND KEYS
- Synthesize sounds with AudioTrack (media usage), short PCM envelopes with fades to avoid speaker pops. No audio files.
- Separate toggles: 1 s metronome, start/end beep, dodge warning, tray transition. Custom red volume control. Change the media volume silently (setStreamVolume with flags 0), because the volume keys are always consumed. Show a dim notice in Settings if the media volume is 0.
- ENTER, NUMPAD ENTER and SPACE trigger START / STOP or the next strip or stage. Volume keys may do the same through a Settings toggle, default OFF.
- Handle hardware keys in Activity.dispatchKeyEvent and consume them, so a focused button does not fire as well. Ignore events with repeatCount > 0. Debounce 300 ms. Disable these triggers while Settings, a keypad, TOOLS or a dialog is open.

8. SETTINGS (Jetpack DataStore Preferences)
- Phase 1: plug IP, fake-plug toggle, brightness, focus timeout, relayOffsetMs, LED off, initial_state off, sound toggles and volume, count-in, volume-key toggle, last used mode, base and step.
- Later: strip anchor and strip mode (Phase 2); password, RED NIGHT, presets with optional local JSON export/import, and a protocol test (Phase 4).
- Protocol test: after a warning, fire 0.5, 1.2 and 2.7 s, and show the echoed timer_duration and HTTP round-trip time. It checks the protocol only, not real light time.

============================================================
4. MAIN SCREEN (PRINT): LAYOUT AND EXACT STRINGS
============================================================
Portrait, 9:20 reference, generous pure black space, zero clutter:

1. Dim status row.
   - Left: small red dot + "PLUG OK" | "CONNECTING" | "PLUG OFFLINE" | "AUTH ERROR" | "BAD GEN1" | "AUTO TIMER ON" | "SIMULATED" ("SIMULATED" gets a crisp outlined badge).
   - Right: "ENLARGER OFF" | "ENLARGER ON" | "BULB CHECK" | "VERIFY PLUG" | "CHECK PAPER" | "STOP FAILED".
   - LONG-PRESS opens Settings. TRIPLE-TAP resets brightness to 0.15f. A single tap does nothing. No gear icon.
   - "CHECK PAPER" stays until I acknowledge it.
2. Three equal tabs: "FOCUS", "TEST STRIP", "PRINT". Active: #FF0000 fill, #000000 text. Inactive: thin #990000 outline and text. Hide TEST STRIP until Phase 2.
3. Dominant center element, about 1/3 of the screen height: "14.1" in huge bold #FF0000 tabular digits with a smaller "s". Long-press opens the keypad for BASE.
4. Below it: "BASE 10.0 s   +½ STOP". Tap opens the keypad for BASE.
5. Two very large square outlined buttons, "−" left and "+" right. Between them a small "OFFSET" above "+½".
6. Label "STEP" above four small buttons: "½", "⅓", "¼", "⅛". Active: #FF0000 fill, #000000 text.
7. Very tall full-width bottom button "START": #FF0000 fill, bold #000000 text. While exposing it becomes "STOP": #000000 fill, thick #FF0000 outline, bold #FF0000 text, so the two states cannot be confused. Beneath it, small and dim: "ENTER = START / STOP".
8. A thin dim #550000 "TOOLS" handle at the bottom edge. Open it by TAP only, never by swipe, because a swipe conflicts with the system home gesture. The flat sheet contains only finished tools: LINEAR MODE (Phase 1), DODGE & BURN and SPLIT-GRADE (Phase 3), TRAY TIMER and PRESETS (Phase 4).

============================================================
5. ARCHITECTURE, TESTS AND PHASES
============================================================

ARCHITECTURE
- MVVM with unidirectional state (StateFlow), Jetpack Compose, Coroutines, kotlinx.serialization, OkHttp, DataStore Preferences and manual DI through a simple app container. No Hilt or Dagger.
- Model the exposure as an explicit state machine, including UNKNOWN and STOP FAILED. Keep it in pure Kotlin so it can be unit tested.

UNIT TESTS (JUnit 4, kotlinx-coroutines-test, MockWebServer), written in the phase that introduces the feature
- F-stop math, 1/24-stop offsets, fraction formatting, singular/plural, no drift after repeated + and −, Locale.ROOT under a Czech default locale.
- Offset sign, rounding, blocked minimum values, display formatting.
- JSON for fractional toggle_after (0.5, 1.25, 14.14), timer_duration, and a missing apower or timer_duration.
- Private IP validation.
- State machine: START timeout, lost START response, no automatic re-fire, STOP during START, STOP FAILED, Wi-Fi loss during exposure, was_on == true, output still on after the end, auto_on or auto_off == true, START blocked during FOCUS.
- Key handling: held ENTER fires once.
- Test strips: centered and upward, cumulative and separate, offset applied per firing.
- Dodge/burn math, overlap rejection, split-grade order (Phase 3).
- Digest Auth: header parsing, response calculation, base64 nonce, stale=true (Phase 4).

PHASES (stop for my review after each one)
- Phase 1: CLAUDE.md, theme and custom components, both plug clients with all safety rules, PRINT, FOCUS, LINEAR MODE, sounds, key handling, Phase 1 settings, unit tests.
- Phase 2: TEST STRIP.
- Phase 3: DODGE & BURN and SPLIT-GRADE.
- Phase 4: TRAY TIMER, presets, mDNS discovery, Digest Auth, RED NIGHT, protocol test.

DEFINITION OF DONE FOR EVERY PHASE
- assembleDebug, testDebugUnitTest and lintDebug all pass.
- Search the code for forbidden items (Toast, Snackbar, AlertDialog, TextField, performHapticFeedback, Vibrator, colors outside the palette) and fix any hit.
- Hide unfinished features instead of showing placeholders.
- Commit the phase to git (run git init first if needed). Do not push.
- Report what was built, the APK path, what I should test by hand, and what remains unverified. Never claim real-plug behaviour was tested unless I confirmed it.

CLAUDE.md (create it first, keep it concise)
- Color palette, no system UI leaks, zero vibration, English darkroom copy with a decimal point, offline and no-backup policy, targetSdk 36, manual DI.
- Shelly rules: private IPs only, never re-fire an exposure automatically, STOP bypasses everything, START only after confirmed OFF, the plug decides the end of the exposure, offset sign and per-firing use.
- The phase list and the definition of done.

README
- First plug setup, and testing without paper first.
- MIUI: disable battery saving for the app.
- Before a session: Do Not Disturb, airplane mode with Wi-Fi on, phone charged and unplugged.
- Do a safelight fog test of the phone screen with my own paper before relying on it.

Start with Phase 1 now.
