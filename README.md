# RedStop - f-stop darkroom timer

**English** | [Čeština](README.cs.md)

An offline f-stop enlarger timer for Android phones and tablets. It switches the enlarger through a Shelly Gen2+ smart plug
over local Wi-Fi: no internet, no cloud, no account, no ads. The whole app is pure red on black.

**Beta (0.6.0).** It was tested with a real plug and a lamp, but not yet in a whole printing session with paper. Try it with SIMULATED PLUG first, and check your own plug without paper before you rely on it.

**[User guide with screenshots](docs/GUIDE.md)**: setup, step-by-step procedures, all settings and messages.

| TEST | PRINT | DEV |
|---|---|---|
| <img src="docs/images/test-pick.png" width="230" alt="Finished test strip, the best strip is picked"> | <img src="docs/images/print-fstop.png" width="230" alt="PRINT in f-stop mode"> | <img src="docs/images/dev-running.png" width="230" alt="Developer timer with REPEAT on"> |

On a tablet in landscape the time and one very large button are on the left, everything you set is on the right:

| TEST on a tablet | PRINT on a tablet |
|---|---|
| <img src="docs/images/tablet-pick.png" width="400" alt="Finished test strip on a tablet, the best strip is picked"> | <img src="docs/images/tablet-print.png" width="400" alt="PRINT on a tablet in landscape"> |

## Features

**Enlarger**
- **FOCUS:** light for composing and focusing. It goes off by itself after a set time, and when you leave the screen.
- **PRINT:** times from 0.3 to 900 s, in seconds or in stops (1, ½, ⅓, ¼, ⅛), with an offset of up to ±5 stops from the
  base time.
- **NEW PRINT SIZE:** estimates the new time when you change the size of the print or the aperture, for 35 mm and medium format, with
  papers in cm and inches, also for a crop.
- **TEST:** strips in stops or in seconds, 2 to 10 of them, cumulative or separate. The app says which strip to cover.
  - In seconds the step can equal the base time: every START then gives the same exposure, like a classic timer.
  - MANUAL waits for START before every strip. AUTO runs all of them, with a dark pause of 3 to 30 s for moving the card.
  - Tap the best strip to use its time in PRINT. The results stay stored until the next test.
- Optional count-in, metronome and beeps, and a correction for the delay of the relay.

**Developer**
- **DEV:** a clock from 0:01 to 60:00 with signals every half-minute and minute. One tap starts it and one tap stops it.
- REPEAT starts the time again for the next print. The timer keeps running on the other tabs.

**Safety**
- The plug itself ends every exposure, so the lamp does not depend on the phone or on Wi-Fi to go out.
- START works only after the plug has confirmed that the lamp is off. No exposure is ever repeated by itself.
- STOP has priority over everything. If the plug does not confirm it, the app keeps sending OFF and tells you.
- CHECK PAPER warns you when an exposure cannot be trusted.

**Darkroom use**
- Own keypad and messages in red. The app opens no bright keyboard, notification or dialog, and never vibrates.
- Brightness from 1 % inside the app. Tapping the top row three times brings it back to 15 %.
- Tablets have a landscape layout of their own. You can turn a tablet at any time, also during an exposure.
- ENTER, SPACE and, if you allow it, the volume keys work as START and STOP.

**Privacy**
- The app talks only to private addresses on your own network. It collects nothing.

Planned: dodge and burn, split-grade.

## Download

| Version | Date | APK | Changes |
|---|---|---|---|
| **0.6.0-beta** | 2027-01-01 | [RedStop-0.6.0-beta.apk](https://github.com/KU13AR/RedStop/releases/download/v0.6.0-beta/RedStop-0.6.0-beta.apk) | [What is new](CHANGELOG.md#060-beta-2027-01-01): NEW PRINT SIZE |
| 0.5.1-beta | 2026-12-31 | [RedStop-0.5.1-beta.apk](https://github.com/KU13AR/RedStop/releases/download/v0.5.1-beta/RedStop-0.5.1-beta.apk) | [What is new](CHANGELOG.md#051-beta-2026-12-31), with the tablet layout of 0.5.0 |
| 0.4.1-beta | 2026-12-31 | [RedStop-0.4.1-beta.apk](https://github.com/KU13AR/RedStop/releases/download/v0.4.1-beta/RedStop-0.4.1-beta.apk) | [What is new](CHANGELOG.md#041-beta-2026-12-31) |

All versions are in [Releases](https://github.com/KU13AR/RedStop/releases). How to install the file:
[guide, chapter 1](docs/GUIDE.md#1-what-you-need).

## Requirements

- **Phone:** Android 8.0 or newer, used upright. Tested on a Pixel 10 Pro with Android 17, and in
  emulators with Android 8, 12 and 15.
- **Or a tablet:** Android 8.0 or newer, upright or [in landscape](docs/GUIDE.md#tablets).
  Tested on a Lenovo TB128XU with Android 13, and in emulators with Android 8 and 17.
- **Screen:** OLED is the better choice. LCD, which most tablets have, also glows where the picture is black. See
  [Screen and light](#screen-and-light).
- **Plug:** a Shelly smart plug of the second generation or newer, **with a relay**. Tested on the Shelly Plug M Gen3.
  Plug S Gen3, Outdoor Plug S Gen3, AZ Plug and Plus Plug S should work too. The Plug PM Gen3 has no relay and does not work.
  See [all models](docs/GUIDE.md#supported-plugs).
- **Connection:** Wi-Fi only, not Bluetooth. The phone or tablet and the plug are on the same Wi-Fi, which needs no internet,
  or the device connects straight to the Wi-Fi of the plug, without any router. See
  [both ways](docs/GUIDE.md#3-connect-the-plug). The app remembers the plug, and more than one device can use it.

## Screen and light

A red picture does not make a screen a safelight. What matters is the kind of screen, its size, the brightness and the distance.

| | OLED, AMOLED | LCD, IPS, TFT |
|---|---|---|
| Found in | Many newer phones, some tablets | Most tablets, cheaper and older phones |
| Black areas | Switched off, no light | A light behind the picture shines through a little, and that light is white |
| Before use | Fog test | Fog test, always. If it fails, lower the brightness, move it away or cover it with red darkroom film |

A tablet is also several times larger than a phone, so it gives more light at the same brightness. How to recognise your screen
and how to test it: [guide, chapter 5](docs/GUIDE.md#5-fog-test-is-the-screen-safe-for-your-paper).

## Build it yourself

You need the Android SDK and JDK 17 or newer; Android Studio includes both.

```
gradlew assembleDebug testDebugUnitTest lintDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

## Before you open any paper

- **Bright panel on the first launch.** Android shows "Viewing full screen" once. Start the app for the first time in normal
  light. Copying text from the app can also show a bright system panel.
- **A red screen is not automatically safe.** Do the [fog test](docs/GUIDE.md#5-fog-test-is-the-screen-safe-for-your-paper)
  with every paper you use. Repeat it after updating from a version older than 0.2.0: the dim reds are lighter since then.
- **Check the plug.** Shelly does not promise that every plug honours fractions of a second. Go through the
  [checks without paper](docs/GUIDE.md#4-check-your-plug-before-using-paper).
- **After an update from 0.1.0** turn on STAY OFF AFTER POWER LOSS yourself. New installs have it on.

## Reporting a problem

Copy the text from SETTINGS > DIAGNOSTICS and open an [issue](https://github.com/KU13AR/RedStop/issues).
It contains versions, device and plug details and the last STOP FAILED events, but no address and no Wi-Fi name.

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
