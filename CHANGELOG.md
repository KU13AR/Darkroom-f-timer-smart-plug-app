# Changelog

What changed in every version, newest first. The APK files are in
[Releases](https://github.com/KU13AR/RedStop/releases).

## 0.6.0-beta (2027-01-01)

**New**
- NEW PRINT SIZE estimates the time of a print of another size or with another aperture. Open it from the keypad for the time, in PRINT and
  in TEST. It knows 35 mm, 6×4.5, 6×6, 6×7 and 6×9 negatives and the usual papers in cm and inches, takes your own paper size, and
  counts a crop. The result becomes BASE with one tap. It is an estimate: make a test strip.

**Changed**
- The titles of the keypads are shorter: BASE TIME, TIME and MIN:SEC.

**Checked**
- With unit tests, and in an emulator with Android 17 as a phone and as a tablet. Not yet with a real print.

## 0.5.1-beta (2026-12-31)

**New**
- SETTINGS is a larger button with a gear, on phones and tablets. A narrow phone shows only the gear.
- DEV takes any time from 0:01 to 60:00, before it was 0:30 to 10:00. A step of 1 s was added to − and +. In times over
  10 minutes the clock has a long mark every five minutes.

**Fixed**
- DIAGNOSTICS says Device instead of Phone and does not repeat the name of the maker.

**Checked**
- With a real plug on a Pixel 10 Pro with Android 17 and on a Lenovo TB128XU tablet with Android 13.
- In an emulator with Android 17, as a phone and as a tablet.

**Documentation**
- README and the guide are also in Czech. The guide explains what to do when Android does not install the app.

## 0.5.0-beta (2026-12-31)

Not published as an APK; everything in it is part of 0.5.1.

**New**
- Tablets in landscape have their own layout: the time and one very large button on the left, everything you set on the right.
  The large button is always the next step and stays in the same place: START, STOP, TURN ON, USE, SET and DONE.
- Tablets in portrait show the phone layout, enlarged.
- A tablet can be turned at any time, also during an exposure, a test strip or DEV. START is locked for a moment after it.

Phones look the same as before and stay upright.

**Fixed**
- After an update was installed, the app could stay on PLUG OFFLINE until it was closed and opened again.

**Documentation**
- The guide shows the tablet screens and explains OLED and LCD screens, with a stricter fog test.

**Checked**
- Android 8 and 17 in an emulator set up as a tablet, against a simulated plug. Not yet tried on a real tablet.
- Phone layout on a Pixel 10 Pro.

## 0.4.1-beta (2026-12-31)

**Fixed**
- PRINT and the keypad on short screens, such as older 16:9 phones: the time was too small to read. Controls are now a little
  lower there and the time is large again. TEST shows more rows of the table. Taller phones look the same as before.

**Checked**
- Android 8, 12, 15 and 17 in an emulator against a simulated plug.

## 0.4.0-beta (2026-12-31)

Not published as an APK; everything below is part of 0.4.1-beta.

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
