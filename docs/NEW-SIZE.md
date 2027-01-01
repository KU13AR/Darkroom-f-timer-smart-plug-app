# NEW PRINT SIZE: design

**Status: in the app since 0.6.0-beta.** Agreed with the user on 2026-12-31 and 2027-01-01. Not yet checked with a real print.

NEW PRINT SIZE estimates the time of a print when its size or the aperture changes. It only fills in BASE. It never switches the lamp.

## Formula

`new time = old time * ((m2 + 1) / (m1 + 1))^2 * (N2 / N1)^2`

- `m` is the magnification: size of the projected image / size of the negative, both in mm. `N` is the f-number.
- Use full stops for the aperture (`2^stops`), not the rounded f-numbers.
- **From a paper size:** the whole negative fits on the paper. `m = min(paper short / negative short, paper long / negative long)`.
  The order of the sides does not matter. 1 in = 25.4 mm.
- **From CROP:** `m = long side of the whole projected image / long side of the negative`.
- The focal length is not in the formula and is not asked for.
- With the head left where it is, the time is the same for any paper size. What counts is the projection of the whole negative.

| Negative | Size used |
|---|---|
| 35 MM | 24 x 36 mm |
| 6×4.5 | 41.5 x 56 mm |
| 6×6 | 56 x 56 mm |
| 6×7 | 56 x 70 mm |
| 6×9 | 56 x 84 mm |

### Values for unit tests

Old time 10 s, old print 18×24 cm, f/8 for both, unless stated otherwise.

| Negative | New print | m1 > m2 | New time | Stops |
|---|---|---|---|---|
| 35 MM | 18×24 | 6.667 > 6.667 | 10.0000 s | 0 |
| 35 MM | 30×40 | 6.667 > 11.111 | 24.9548 s | +1.319 |
| 35 MM | 30×40, f/5.6 | 6.667 > 11.111 | 12.4774 s | +0.319 |
| 35 MM | 30×40, f/11 | 6.667 > 11.111 | 49.9097 s | +2.319 |
| 35 MM | SET 21×29.7 | 6.667 > 8.250 | 14.5569 s | +0.542 |
| 35 MM | CROP 36 cm | 6.667 > 10.000 | 20.5860 s | +1.042 |
| 35 MM | 8×10 in > 11×14 in | 7.056 > 9.878 | 18.2343 s | +0.867 |
| 6×4.5 | 30×40 | 4.286 > 7.143 | 23.7327 s | +1.247 |
| 6×6, 6×7 | 30×40 | 3.214 > 5.357 | 22.7550 s | +1.186 |
| 6×9 | 30×40 | 2.857 > 4.762 | 22.3152 s | +1.158 |

## Way in and out

- **NEW PRINT SIZE ▾** is at the top left of the time keypad, which PRINT and TEST share. The main screens do not change.
  - PRINT: BASE ... EDIT > NEW PRINT SIZE. TEST: BASE > ENTER TIME > NEW PRINT SIZE.
  - Only on the keypad for the enlarger time, not for DEV, the strip step, the IP address or OLD TIME.
- **OLD TIME** starts with the time that is set: in PRINT with the offset, in TEST the base. A half-typed number is ignored.
- **USE 25.0 s AS BASE** sets BASE and OFFSET 0 and closes NEW PRINT SIZE and the keypad: back to PRINT, or to the BASE TIME panel in TEST.
- **CANCEL** goes back to the keypad and changes nothing.
- Not available during an exposure or a running test.

## Screens

Triangle = opens another screen: NEW PRINT SIZE, OLD TIME and both papers. Filled = selected.

**NEW PRINT SIZE (phone, from the top)**
1. Title `NEW PRINT SIZE`, button `OLD TIME 10.0 s ▾` (time keypad).
2. `NEGATIVE`: 35 MM, 6×4.5, 6×6, 6×7, 6×9.
3. `OLD PRINT` and `NEW PRINT` side by side: paper button with ▾, below it the aperture with − and +, f/2.8 to f/22 in full stops.
   Both start at f/8. Changing the old aperture also sets the new one; changing the new one leaves the old alone.
4. Large new time, below it the change to the nearest ⅓ stop, such as `+1⅓ STOP` (`LESS THAN ⅓ STOP` when it would
   round to 0), and `ESTIMATE · MAKE A TEST STRIP`.
5. CANCEL and USE ... AS BASE (two lines), in the places of CANCEL and SET on the keypad.

**OLD PAPER / NEW PAPER**
1. `CM` / `IN`. It changes the list, not the paper already chosen, so one print can be in cm and the other in inches. Remembered.
2. CM: 10×15, 13×18, 18×24, 20×25, 24×30, 30×40, 40×50, 50×60. IN: 4×6, 5×7, 8×10, 9½×12, 11×14, 12×16, 16×20, 20×24.
3. `SET`, with `OTHER PAPER SIZE` below it: keypads `PAPER WIDTH`, then `PAPER HEIGHT`, which also shows the width. The button then
   shows the size, such as `21×29.7`. One size is remembered for CM and one for IN. The first tap selects it, the next one edits it.
4. `CROP`, with `PART OF THE NEGATIVE` below it: one keypad, title `WHOLE IMAGE · LONG SIDE`, text
   `MEASURE IT ON THE EASEL, ALSO OUTSIDE THE PAPER`. The button then shows `CROP 36 CM`, also on NEW PRINT SIZE.
5. `DONE`.

Range for SET and CROP: 5 to 150 cm or 2 to 60 in. CANCEL on the second keypad of SET drops both numbers.

**Tablet in landscape:** result and the large button (USE or DONE) on the left, everything else on the right, CANCEL at the bottom
right. The result stays visible while a paper is chosen. Upright: the phone layout, scaled.

**Keypad titles without SET, in the whole app:** `BASE TIME`, `TIME` (LINEAR), `MIN:SEC` (DEV). The others have none already. The title
says what is entered, SET at the bottom confirms it.

**Remembered when the app is closed:** negative, CM / IN and the own paper sizes. Papers, CROP and apertures stay while the app runs.
The list opens with the unit of the paper it is about. DONE and USE ignore a tap for 0.6 s after a screen closes.

## Notes for the code (written before the work, against 0.5.1)

- Put the maths in `core/`, pure Kotlin, with the values above as unit tests. No plug code changes. New settings keys only; keep the old.
- `setBase` does not reset the offset: USE must do it, like `usePickedStrip`, and call `lockStart()`, because USE sits where START is.
- Limits: 0.3 s, and `maxBase(linear)` = 600 s in F-STOP, 900 s in LINEAR. Show TOO SHORT or TOO LONG and disable USE, never clamp.
- `Overlay` and `close()` know only one level back. NEW PRINT SIZE needs keypad > NEW PRINT SIZE > paper > keypad.
- The title of `DarkroomKeypad` is centred beside CLR. Check it with NEW PRINT SIZE on narrow phones.
- After the width is confirmed the next keypad is empty and its SET disabled, so a double tap does nothing.
- Check 360 x 640 dp, 1024 x 600 dp and turning a tablet while entering (nothing may be lost).
- Update GUIDE, README, their Czech versions, the keypad screenshot and CHANGELOG.

## For the guide

- CROP: turn on FOCUS, frame the picture, measure the long side of the whole projected image, turn the light off, then enter it. If the
  long side does not fit on the baseboard, measure the short one; for 35 mm multiply it by 1.5.
- CROP is needed when one print is cropped and the other is not, or when the crops differ. With the same crop in both, choosing the papers
  is close enough (35 mm, two thirds of the frame, 18×24 to 30×40: 25.0 s instead of 25.8 s).
- The result is an estimate. A larger print often needs another contrast as well. Make a test strip.

## Accuracy and sources

- **Working f-number** `N * (1 + m / P)`, illuminance falls with its square, P = 1 for symmetric lenses:
  [Wikipedia, f-number](https://en.wikipedia.org/wiki/F-number). Our formula follows from it with P = 1. With P from 0.8 to 1.2 the
  first example (+1.32 stops) moves by about 0.03 stop.
- **The same formula for enlargers,** without measurements: [Afterness](https://www.afterness.com/vico222/enlarger_exp_calc.html).
- **Condenser enlargers** may differ more than diffusion ones, because the efficiency of the condenser changes with the lens position:
  [Photrio](https://www.photrio.com/forum/threads/exposure-compensation.41288/). Opinion, seen only in a search extract.
- **Paper loses speed in long exposures.** Reported as under ⅓ stop from 5 to 100 s (Agfa data, second hand), and as something to correct
  above about a minute: [rec.photo.darkroom, 1999](https://groups.google.com/d/topic/rec.photo.darkroom/GT6hG3MvJw4).
- No peer-reviewed measurement with an enlarger was found. That is why the screen says ESTIMATE.

## Ideas for later, not decided

- Saved prints (P01, P02) with BASE, OFFSET, lens with focal length, aperture, paper, size and crop; NEW PRINT SIZE could start from one.
- Burn steps in stops, recalculated when BASE changes. Half stops of aperture. 4×5 in negatives.
