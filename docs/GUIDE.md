# Darkroom Timer: user guide

For version 0.3.1-beta. The screenshots come from this version, running against a simulated plug, so the plug name and
address in them are only examples.

**Contents**

1. [What you need](#1-what-you-need)
2. [First start](#2-first-start)
3. [Connect the plug](#3-connect-the-plug)
4. [Check your plug before using paper](#4-check-your-plug-before-using-paper)
5. [Fog test: is the screen safe for your paper?](#5-fog-test-is-the-screen-safe-for-your-paper)
6. [Before every session](#6-before-every-session)
7. [The screen at a glance](#7-the-screen-at-a-glance)
8. [FOCUS: compose and focus](#8-focus-compose-and-focus)
9. [TEST: make a test strip](#9-test-make-a-test-strip)
10. [PRINT: expose the print](#10-print-expose-the-print)
11. [DEV: time the developer](#11-dev-time-the-developer)
12. [A whole session, step by step](#12-a-whole-session-step-by-step)
13. [All settings](#13-all-settings)
14. [Messages and problems](#14-messages-and-problems)

## 1. What you need

- An Android phone with Android 8.0 or newer.
- A Shelly plug of the second generation or newer. The app is made for the Shelly Plug M Gen3.
- An enlarger with a lamp that may be switched at the mains. If yours has a transformer or its own electronics, check
  its manual and the load limit of the plug first.
- Wi-Fi that both the phone and the plug can reach. It does not need internet access.

The app has no download yet; the [README](../README.md#build-and-install) says how to build and install it.

## 2. First start

Do this in normal light, with no paper open.

1. Start the app. On the first launch Android shows a **bright "Viewing full screen" panel**. Confirm it. The app cannot
   prevent it, and it can come back after a reinstall or after the app data is cleared.
2. To get to know the app without a plug, tap SETTINGS and turn on SIMULATED PLUG near the bottom. The top row then shows
   a boxed SIMULATED, and nothing real is switched. Turn it off again before you connect your plug.
3. In the phone's own settings, allow the app to run without battery restrictions. On Xiaomi phones: Settings > Apps >
   Darkroom Timer > Battery saver > No restrictions.

## 3. Connect the plug

| | | |
|---|---|---|
| <img src="images/plug-offline.png" width="230" alt="PRINT screen with the PLUG OFFLINE banner"> | <img src="images/find-plug.png" width="230" alt="FIND PLUG showing one plug and the USE button"> | <img src="images/settings-plug.png" width="230" alt="SETTINGS with the plug section, PLUG OK"> |
| No plug yet | The plug was found | Connected |

1. Set the plug up on your Wi-Fi with the Shelly app, or connect the phone to the plug's own Wi-Fi.
2. Make sure the plug has no password. The app cannot log in yet.
3. Connect the phone to the same Wi-Fi. If Android warns that it has no internet, stay connected.
4. In the app tap PLUG SETUP, or SETTINGS at the top.
5. Tap FIND PLUG, wait a few seconds and tap USE under your plug. The search only reads; it never switches anything.
   If nothing is found, tap SEARCH AGAIN.
6. You can also type the address yourself under PLUG IP. On the plug's own Wi-Fi it is `192.168.33.1`. Only private
   addresses are accepted.
7. The top row must now show **PLUG OK**. If it shows something else, see [Messages](#14-messages-and-problems).

Leave STAY OFF AFTER POWER LOSS on. The plug then stays dark when the power comes back, instead of lighting the enlarger
over open paper. The plug keeps this setting even if you later turn it off in the app.

## 4. Check your plug before using paper

This is a beta version, so do these checks once with the lamp and **without paper**.

1. **START and STOP.** In PRINT set 10 s and tap START. The lamp goes on and off by itself. Start again and tap STOP: the
   lamp goes off at once. Keep watching until the original 10 s are over; it must stay off.
2. **Lost Wi-Fi.** Start 20 s and turn off the phone's Wi-Fi. The lamp must still go out after 20 s, because the plug
   ends the exposure, not the phone. Turn Wi-Fi on again.
3. **Fractions of a second.** Expose 1.0 s and then 1.5 s and compare them by eye or on a video. Shelly does not promise
   that every plug honours fractions.
4. **FOCUS.** Turn the light on in FOCUS and go to another tab. The light must go off.

If any of these fails, do not use the app for prints yet and [report it](#reporting-a-problem).

## 5. Fog test: is the screen safe for your paper?

A red screen is not automatically safe. Test every type of paper you use:

1. Set the brightness you want to work with in SETTINGS > SCREEN.
2. In the dark, put a coin on a piece of the paper, at the real working distance from the phone. Leave the plug connected,
   so its red light is tested too.
3. Wait at least as long as a whole print takes, then develop the paper.
4. If you can see the outline of the coin, lower the brightness or move the phone away, and repeat the test. If the light
   of the plug is the cause, turn off PLUG LED (RED).

Panchromatic materials must not see the screen at all.

## 6. Before every session

- Turn on Do Not Disturb.
- Turn on airplane mode, then turn Wi-Fi back on.
- Charge the phone and **unplug** it: charging can light up the screen.
- Start the app and wait for PLUG OK before you open the paper.

## 7. The screen at a glance

<img src="images/print-fstop.png" width="230" alt="PRINT screen in F-STOP mode">

- **Top row:** on the left the connection to the plug, on the right the state of the enlarger as the plug reported it.
  SETTINGS is in the middle and is locked during an exposure.
- **Tabs:** FOCUS, TEST, PRINT and DEV.
- **The large button at the bottom** starts and stops. START has a thin outline and shows its time. STOP has a thick
  outline and a square, and reacts as soon as you touch it.
- **Filled** means selected. **Dark red** means not available now.
- **Too dark to read?** Tap the top row quickly three times, next to the SETTINGS button. The brightness returns to 15 %.

A keyboard also works: ENTER or SPACE is START and STOP. You can allow the volume keys to do the same in SETTINGS. In FOCUS
keys can only turn the light off, never on.

## 8. FOCUS: compose and focus

<img src="images/focus.png" width="230" alt="FOCUS with the enlarger light on">

1. Open FOCUS and tap TURN ON.
2. Compose and focus.
3. Tap TURN OFF.

The light also goes off by itself after 300 s (change it in SETTINGS > FOCUS AUTO OFF), and as soon as you open another tab
or SETTINGS, lock the phone or leave the app.

## 9. TEST: make a test strip

### Set it up

| | |
|---|---|
| <img src="images/test-ready.png" width="230" alt="TEST ready to start, table of five strips"> | <img src="images/test-base.png" width="230" alt="BASE TIME panel in F-STOP mode"> |
| Ready to start | The BASE panel |
| <img src="images/test-setup.png" width="230" alt="TEST STRIP SETUP with the slider"> | <img src="images/test-setup-auto.png" width="230" alt="TEST STRIP SETUP with AUTO and the dark pause"> |
| Number of strips and step | AUTO and the dark pause |

1. Open TEST. The two boxes with a triangle open the settings.
2. Tap **BASE** and set the time you expect to be about right. Here you also choose the kind of steps:
   - **F-STOP:** every strip differs by the same part of a stop, so the steps look even on paper. Good for most tests.
   - **LINEAR:** every strip differs by the same number of seconds.
3. Tap the **box next to it** and choose:

| Setting | Choices | Meaning |
|---|---|---|
| STRIPS | 2 to 10 | Drag the slider or tap it. LONGEST is the total time of the longest strip |
| STEP BETWEEN STRIPS | 1, ½, ⅓, ¼, ⅛ stop, or 0.5, 1, 2, 5 s | Start with ½ stop; use smaller steps for a second, finer test |
| BASE IS | THE MIDDLE STRIP, or STRIP 1 | Where your BASE time lies. With an even number of strips the button names the strip, for example STRIP 6 of 10 |
| EXPOSURES | CUMULATIVE or SEPARATE | See below |
| STARTING THE STRIPS | MANUAL or AUTO | See below |
| DARK PAUSE | 3, 5, 7, 10, 15 or 30 s | Only for AUTO: the time you have to move the card |

**CUMULATIVE** starts with the whole paper open. After every exposure you cover one more strip, so the exposures add up. It
is quick, and the card moves in one direction only.

**SEPARATE** gives every strip its whole time in a single exposure, with all the others covered. The lamp then behaves as
it will in the final print, so it is better for short times. In CUMULATIVE the lamp warms up again for every step, and a
print made in one exposure can come out slightly darker than the strip.

If the times do not work out, for example when a strip would be shorter than 0.3 s, the screen says so and the test does
not start. Use a smaller step or a longer BASE, or set BASE IS to STRIP 1.

### Expose by hand (MANUAL)

<img src="images/test-between.png" width="230" alt="TEST between two strips, COVER STRIP 1">

1. Put the paper on the easel and tap START.
2. When the lamp goes off, the screen says what to do with the card, for example COVER STRIP 1. In SEPARATE it says which
   strip to uncover.
3. Move the card and tap START again. Repeat until the last strip.

To finish early, tap END between two strips.

### Let it run by itself (AUTO)

<img src="images/test-auto-pause.png" width="230" alt="Dark pause of AUTO, three seconds left">

1. Tap START once.
2. After every strip the lamp stays off for the dark pause. Move the card meanwhile. The last three seconds beep.
3. The next strip starts by itself, until the last one.

If you leave the app, or the plug does not answer, AUTO does not light the lamp again by itself. It waits for START.

### STOP

STOP turns the lamp off, cancels all the remaining strips and ends the test, in MANUAL and AUTO alike. A strip that was
interrupted cannot be used. Take fresh paper and tap NEW.

### Choose the best strip

| | |
|---|---|
| <img src="images/test-pick.png" width="230" alt="Finished test with one strip picked"> | <img src="images/test-stopped.png" width="230" alt="Stopped test, only the finished strip can be picked"> |
| Finished test | Stopped test: only finished strips can be picked |

1. Develop the strip and judge it in normal light. The results stay on the screen, even after you close the app.
2. Tap the row of the best strip.
3. Tap USE ... IN PRINT. The app opens PRINT with this time.
4. Tap NEW when you want to make another test.

## 10. PRINT: expose the print

| | | |
|---|---|---|
| <img src="images/print-linear.png" width="230" alt="PRINT in LINEAR mode"> | <img src="images/keypad.png" width="230" alt="Keypad for the time"> | <img src="images/print-running.png" width="230" alt="Running exposure with STOP"> |
| LINEAR: seconds | Typing a time | Exposure running |

1. Choose **F-STOP** or **LINEAR**. The time stays the same when you switch.
2. Set the time:
   - Tap BASE ... EDIT (in LINEAR it is ENTER TIME) and type it. PREV is the time you had before.
   - Or change it with − and +. Hold them to go on. In F-STOP they show the time you would get; in LINEAR one step is
     0.1 or 1 s.
3. Put the paper in and tap START. The remaining time counts down.
4. STOP ends the exposure early. The app never continues or repeats an exposure by itself.

In F-STOP the app keeps your BASE and adds the OFFSET. Example: BASE 10 s with OFFSET +½ gives 14.1 s, and +1 gives 20 s.
This makes changes easy to note and to repeat at another size. The offset can be up to 5 stops either way.

Times can be from 0.3 s to 900 s; a BASE typed in F-STOP can be up to 600 s.

**4 s COUNT-IN** in SETTINGS gives you four beeps before the lamp goes on, so you can get your hands ready for dodging.

## 11. DEV: time the developer

| | |
|---|---|
| <img src="images/dev-running.png" width="230" alt="DEV running with REPEAT on"> | <img src="images/dev-stopped.png" width="230" alt="DEV stopped, STOPPED AT 0:22"> |
| Running, with REPEAT on | Stopped by hand |

1. Choose 1:00, 1:30 or 2:00, or tap SET for any time from 0:30 to 10:00.
2. Slide the paper into the developer and tap the play button once.
3. One turn of the clock is the whole time; the large number is what is left. Tap the square to stop early. STOPPED AT then
   shows how long the paper was in.

There is no pause. The app ignores taps for 0.6 s after every start, stop and end, so an accidental double tap does no harm.

**REPEAT** is the button with the round arrow. Filled means on. The time then starts again by itself, for example when you
develop several prints one after another. The clock shows the round and the total time. Turn REPEAT off while the time runs,
and the current round is the last one.

**What you hear**

| Signal | Meaning |
|---|---|
| Short low beep | Half a minute |
| Longer, higher beep | A full minute |
| End signal once | A round is over and the next one has started |
| End signal three times | The time is over |

The timer runs on when you go to another tab, and the DEV tab shows the time left. Do not lock the phone: Android may delay
the beeps while it sleeps.

## 12. A whole session, step by step

1. Prepare the phone ([Before every session](#6-before-every-session)) and wait for PLUG OK.
2. **FOCUS:** compose and focus, then turn the light off.
3. **TEST:** BASE 10 s, F-STOP, 5 strips, ½ stop, CUMULATIVE. Expose the strip.
4. **DEV:** start the timer when the strip goes into the developer.
5. Fix the strip and judge it in normal light, with your paper safely put away.
6. **TEST:** tap the best row and USE ... IN PRINT. If the right time lies between two strips, use the closer one and
   correct it in PRINT, for example by ¼ stop.
7. **PRINT:** put in a full sheet and tap START.
8. **DEV:** develop the print for the same time as the strip.
9. Write down BASE and OFFSET.

## 13. All settings

| | |
|---|---|
| <img src="images/settings-exposure.png" width="230" alt="SETTINGS, exposure, screen and sound"> | <img src="images/settings-about.png" width="230" alt="SETTINGS, service and about"> |

| Setting | What it does | New install |
|---|---|---|
| FIND PLUG, PLUG IP | Connect the plug | `192.168.33.1` |
| PLUG LED (RED) | A dim red light on the plug, whether the lamp is on or off. Off = no light on the plug | ON |
| STAY OFF AFTER POWER LOSS | The plug stays off when the power returns | ON |
| FOCUS AUTO OFF | 60, 120, 180, 300, 420 or 600 s | 300 s |
| RELAY OFFSET | Corrects every exposure by up to ±500 ms. Plus adds time | 0 ms |
| 4 s COUNT-IN | Four beeps before an exposure you start yourself | OFF |
| VOLUME KEYS = START / STOP | The volume keys work as the main button. They never change the volume in the app | OFF |
| BRIGHTNESS | 1 to 100 %, only inside the app | 10 % |
| VOLUME | The media volume of the phone | as the phone |
| 1 s METRONOME | A tick every second of an exposure | ON |
| START / END BEEP | Beeps when an exposure starts and ends | ON |
| SIMULATED PLUG | Try the app without a plug | OFF |

**RELAY OFFSET** can stay at 0 for normal times. Change it only if you have measured that the lamp is lit too long or too
short. It is added to every single exposure, also to every strip of a test.

## 14. Messages and problems

| You see | What it means | What to do |
|---|---|---|
| PLUG OFFLINE | The plug does not answer | Check the Wi-Fi of the phone and the power of the plug, then PLUG SETUP > FIND PLUG |
| AUTH ERROR | The plug has a password | Remove the password in the Shelly app or on the web page of the plug |
| BAD GEN1 | A first-generation plug | It is not supported |
| AUTO TIMER ON | The plug has a timer of its own, which would spoil exposures | Tap DISABLE AUTO TIMERS |
| VERIFY PLUG | The app cannot confirm the state of the lamp right now | Look at the lamp and wait for the plug to answer |
| ENLARGER ON | The lamp is on although nothing is running | Tap SWITCH OFF |
| BULB CHECK | The lamp takes hardly any power | Check the bulb and the switch of the enlarger. An LED lamp can cause this too |
| NOT STARTED · NO ANSWER | The lamp did not go on | The paper is fine. Start again |
| CHECK PAPER | The exposure cannot be trusted | Do not use this paper. Tap OK to go on |
| PLUG TIMER SET TO ... | The plug took a different time than the app asked for | Do not use this paper. Repeat the check of fractions in [chapter 4](#4-check-your-plug-before-using-paper) |
| TOO SHORT, TOO LONG | The time is outside the allowed range | Change the time or the step |

### STOP FAILED

<img src="images/stop-failed.png" width="230" alt="STOP FAILED screen">

The plug has not confirmed that it switched off, so the lamp may still be on.

1. Look at the lamp. **If it is lit, unplug it.**
2. The app keeps sending OFF and closes the screen by itself as soon as the plug confirms it. OFF sends it again at once.
3. If the lamp is dark and you want to go on, tap LIGHT IS OFF. The app keeps trying in the background, and START stays
   blocked until the plug confirms.

### Reporting a problem

1. Go to SETTINGS > ABOUT > DIAGNOSTICS and tap COPY. A red panel shows what will be copied: versions, phone and plug
   details, and the last STOP FAILED events. It contains no address and no Wi-Fi name.
2. Tap COPY again. From Android 13 on this can show a **bright system panel**, so do it away from open paper.
3. Open an issue at https://github.com/KU13AR/Darkroom-f-timer-smart-plug-app/issues, paste the text and describe what you
   did and what happened.
