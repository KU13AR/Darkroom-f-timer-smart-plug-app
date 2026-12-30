# Darkroom Timer

An offline f-stop enlarger timer for Android. It switches the enlarger through a Shelly Gen2+ smart plug
(primary target: Shelly Plug M Gen3) over local Wi-Fi. No cloud, no account.

**Beta (0.3.1).** Try it with SIMULATED PLUG first, and check your own plug with scrap paper before you rely on it.

Available now: PRINT, FOCUS and TEST (test strips, in seconds or in stops) and DEV, a timer for developing paper. Dodge & burn and split-grade come later.

## Build and install

```
gradlew assembleDebug testDebugUnitTest lintDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

## First run: in normal light, without paper

1. Start the app once. Android shows a **bright "Viewing full screen" panel** on the first launch; confirm it.
   The app cannot suppress it, and it can return after a reinstall or after clearing app data.
2. Tap SETTINGS at the top of the screen.
3. Turn on SIMULATED PLUG and get to know the app. The status row shows a boxed SIMULATED.

## First plug setup

1. Put the phone on the same Wi-Fi as the plug, then tap PLUG SETUP > FIND PLUG and USE the plug it shows.
   You can also type the address under PLUG IP. On the plug's own Wi-Fi it is `192.168.33.1`.
   Only private addresses are accepted. The search only reads; it never switches anything.
2. If Android says that the Wi-Fi has no internet, choose to stay connected.
3. Turn SIMULATED PLUG off. The status row must show PLUG OK.
   - AUTO TIMER ON: the plug has its own timer, which would spoil exposures. Use the button to disable it.
   - AUTH ERROR: the plug has a password. Remove it for now; login comes in Phase 4.
   - BAD GEN1: first-generation plugs are not supported.
4. Keep STAY OFF AFTER POWER LOSS on. It is the default of a new install; after an update from 0.1.0 turn it on yourself.
   The plug keeps it even after you turn the switch off in the app.
   PLUG LED (RED) is on by default: a dim red light whether the lamp is on or off. Turn it off if it fogs your paper;
   include it in the fog test below.
5. Test with the lamp but **without paper**: START, STOP, FOCUS, and switching the phone's Wi-Fi off mid-exposure.
   The lamp must go out by itself.

Whether the plug honours fractions of a second (14.14 s) is not guaranteed by Shelly's documentation.
Compare 1.0 s and 1.5 s by eye or with a video. If the plug reports a different time than requested,
the app shows PLUG TIMER SET TO ... and CHECK PAPER.

## Phone setup (Xiaomi / MIUI)

- Settings > Apps > Darkroom Timer > Battery saver: **No restrictions**.
- Leave only the needed apps installed, so nothing lights up the screen.

## Before every session

- Do Not Disturb on.
- Airplane mode on, then Wi-Fi back on.
- Phone charged and **unplugged** (charging can light up the screen).
- Start the app before opening the paper.

## Safelight fog test

A red screen is not automatically safe for your paper. Repeat this test after updating from a version older than 0.2.0: the dim reds are lighter since then. Put a coin on a piece of your paper at the real working
distance from the phone, at your working brightness, for as long as a print takes, then develop it. If the coin
leaves an outline, lower the brightness or move the phone away. Repeat for every paper type. Panchromatic
materials must not see the screen at all.

## Test strip

1. In TEST tap BASE to enter the middle time, and the box next to it to choose 2 to 10 strips with the slider,
   the step between strips and the mode. LONGEST is the total time of the longest strip. An even number has no middle strip:
   BASE then goes to the one the setup names, for example STRIP 6 of 10. A long table scrolls and follows the current strip.
   With LINEAR the strips are 0.5, 1, 2 or 5 seconds apart, with F-STOP 1, ½, ⅓, ¼ or ⅛ stop.
2. START exposes one strip and then waits. Between strips the app says what to cover.
   - CUMULATIVE: strip 1 is exposed with the whole paper open; then cover one more strip each time.
   - SEPARATE: only one strip is uncovered for each exposure.
   With AUTO the first START runs all strips. Between them the lamp stays off for 3 to 30 s (5 by default) while you
   move the card, and the last three seconds beep. Only STOP interrupts it, and STOP ends the test. If you leave the
   app or the plug does not answer, AUTO waits for START instead of lighting the lamp.
3. STOP or CHECK PAPER ends the test and leads to NEW, in MANUAL and AUTO alike. Between strips END does the same.
   Start again on fresh paper. Opening another tab asks first: END TEST STRIP or STAY.
4. The results stay stored, also after closing the app. Develop the strip, judge it in normal light,
   tap the best row and press USE ... IN PRINT. It becomes the new time in PRINT, in the same LINEAR or F-STOP mode.
5. If the right time lies between two strips, fine-tune it in PRINT with a small step.

In CUMULATIVE mode the longer times are made of several exposures and the bulb warms up in each of them, so one
continuous print can come out slightly darker. SEPARATE avoids this and is the better choice for short times and small steps in seconds.

## DEV: developing paper

Choose 1:00, 1:30, 2:00 or SET your own time from 0:30 to 10:00, then press play. One turn of the clock is the
whole time, with a mark at every full minute. The large number is the time left. One tap
starts and one tap stops; taps within 0.6 s of a start, a stop or the end are ignored, so a double tap does no harm. After a
stop, STOPPED AT shows how long the paper has been in the developer. There is no pause. There is one beep every 30 s, a
different one every full minute, and the end signal sounds three times. With REPEAT a round that continues ends with a
single end signal. DONE and STOPPED AT stay until the next start.

The button with the round arrow is REPEAT (filled = on, remembered). The time then starts again by itself, with the same
signals in every round, and the clock shows the round and the total time. Switched off while running, the current round is
the last one. The timer keeps running on the other tabs and
the DEV tab shows the time left. Keep the app open: Android may delay the beeps when the phone sleeps.

## Controls

| Action | Result |
|---|---|
| SETTINGS in the top row, or PLUG SETUP while the plug is unreachable | SETTINGS; locked during an exposure |
| Triple-tap the status row | Brightness back to 15 % |
| LINEAR / F-STOP | Seconds or stops, for the time and for the strips |
| Tap − or +, or hold it | One step, or continuous change |
| Hold the big time, tap BASE or ENTER TIME | Keypad |
| ENTER, NUMPAD ENTER, SPACE, and volume keys if enabled | START / STOP; also in DEV |
| Leave FOCUS, open SETTINGS or leave the app | The focus light goes off |

## Reporting a problem

SETTINGS > DIAGNOSTICS copies the versions, plug details and relay offset, without addresses or the Wi-Fi name. Open an
issue at https://github.com/KU13AR/Darkroom-f-timer-smart-plug-app. From Android 13 on, copying shows a bright system
panel that the app cannot hide: do it away from open paper.

## When something goes wrong

CHECK PAPER means that the exposure cannot be trusted. The app never repeats an exposure by itself.
STOP FAILED means that the plug has not confirmed OFF and the lamp may be on: pull the plug if it stays lit. The app keeps
sending OFF and reading the plug, and closes the screen once the plug reports OFF. If you can see that the lamp is dark, tap
LIGHT IS OFF: the app keeps trying behind the scenes and START stays blocked until the plug confirms.

## License

Made for the darkroom community. Copyright (C) 2026 KU13AR.

This program is free software: you can redistribute it and/or modify it under the terms of the GNU General Public
License, version 3 or later, as published by the Free Software Foundation. It comes WITHOUT ANY WARRANTY. See
[LICENSE](LICENSE).

### Third-party software

Everything inside the app may be combined with GPL-3.0. Licenses as stated by the libraries themselves, checked for 0.3.0:

| Library | License |
|---|---|
| AndroidX: Compose (UI, Foundation, Animation, Runtime), Activity, Core, Lifecycle, DataStore and the parts they bring along | Apache-2.0 |
| Protocol Buffers, inside DataStore | BSD-3-Clause |
| Kotlin standard library, kotlinx.coroutines, kotlinx.serialization, JetBrains annotations | Apache-2.0 |
| OkHttp, Okio | Apache-2.0 |
| Public Suffix List, a data file inside OkHttp | MPL-2.0 |
| Guava ListenableFuture, JSpecify | Apache-2.0 |

Used only for the tests and not part of the app: JUnit 4 (EPL-1.0), Hamcrest (BSD-3-Clause), OkHttp MockWebServer and
kotlinx-coroutines-test (Apache-2.0).
