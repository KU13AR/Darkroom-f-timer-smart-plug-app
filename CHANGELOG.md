# Changelog

What changed in every version, newest first. The APK files are in
[Releases](https://github.com/KU13AR/RedStop/releases).

## 0.4.0-beta (2026-12-31)

The app is now called **RedStop**; until 0.3.1 it was Darkroom Timer.

**New**
- TEST in seconds: the step between strips can equal the base time (BASE). Every START then gives the same exposure, like a
  classic darkroom timer. SET takes any step from 0.3 to 60 s.
- New name and icon.
- NO RELAY tells you that a Shelly only measures and cannot switch, for example Plug PM Gen3.

**Changed**
- The app always opens on FOCUS. It returns to the last screen only from another app or the lock screen, or while something
  is still running.
- TEST in seconds: when the shortest strip would get less than 0.3 s, the base time moves to STRIP 1 instead of blocking the
  test. The middle strip comes back as soon as the times allow it.
- The strip setup is more compact and fits on larger phones without scrolling.

**When you update from 0.3.1**
- Your step between strips stays as it was. Tap BASE once to use the new one.
