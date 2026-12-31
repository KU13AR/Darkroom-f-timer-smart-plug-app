package cz.kubav.darkroomtimer.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cz.kubav.darkroomtimer.core.ClockTime
import cz.kubav.darkroomtimer.core.ExposureTiming
import cz.kubav.darkroomtimer.core.StripTest
import cz.kubav.darkroomtimer.engine.EnlargerState
import cz.kubav.darkroomtimer.engine.Phase
import cz.kubav.darkroomtimer.settings.AppSettings
import cz.kubav.darkroomtimer.settings.Tab
import cz.kubav.darkroomtimer.ui.components.DarkroomBanner
import cz.kubav.darkroomtimer.ui.components.DarkroomButton
import cz.kubav.darkroomtimer.ui.components.Label
import cz.kubav.darkroomtimer.ui.components.WIDE_BUTTON_HEIGHT
import cz.kubav.darkroomtimer.ui.components.WideAction
import cz.kubav.darkroomtimer.ui.components.WidePanes
import cz.kubav.darkroomtimer.ui.components.blockTouches
import cz.kubav.darkroomtimer.ui.components.wideTextSize
import cz.kubav.darkroomtimer.ui.theme.Darkroom

private val FOOTER = 80.dp
private val TABLE_HEADER = 20.dp

/** The main screen of a tablet in landscape. The left bottom is always the next step. */
@Composable
internal fun WideMainScreen(
    model: MainViewModel,
    settings: AppSettings,
    screen: ScreenState,
    plug: EnlargerState,
    test: StripTest?,
    gapEndsAt: Long?,
    busy: Boolean,
) {
    val tab = settings.tab
    WidePanes(
        Modifier.fillMaxSize(),
        left = {
            StatusRow(
                model, plug,
                settingsEnabled = tab == Tab.FOCUS || (!busy && plug.phase == Phase.Idle),
            )
            when (tab) {
                Tab.FOCUS -> {
                    FocusPane(model, settings, plug)
                    FocusButton(model, plug)
                }
                Tab.TEST_STRIP -> TestLeft(model, settings, screen, plug, test, gapEndsAt, busy)
                Tab.PRINT -> {
                    MainTime(model, settings, screen, plug, inPrint = true, Modifier.weight(1f))
                    val target = ExposureTiming.formatSeconds(model.targetSeconds(settings, screen))
                    WideStart("START $target s", plug.stoppable, model)
                }
                Tab.DEV -> {
                    val dev by model.dev.collectAsStateWithLifecycle()
                    Spacer(Modifier.height(12.dp))
                    DevClock(model, dev, settings, Modifier.fillMaxWidth().weight(1f))
                    Spacer(Modifier.height(12.dp))
                    DevButton(model, dev.running, Modifier.fillMaxWidth(), WIDE_BUTTON_HEIGHT)
                }
            }
        },
        right = {
            Tabs(model, tab)
            Spacer(Modifier.height(16.dp))
            // Banners may cover the controls, never the time, the main button, END or NEW.
            Box(Modifier.weight(1f)) {
                Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
                    when (tab) {
                        Tab.FOCUS -> Unit
                        Tab.TEST_STRIP -> TestRight(model, settings, screen, plug, test, busy)
                        Tab.PRINT -> TimeControls(model, settings, screen, plug, inPrint = true)
                        Tab.DEV -> DevRight(model, settings)
                    }
                }
                Banners(
                    model, screen, plug, hideOffline = test?.running == true || tab == Tab.DEV,
                    Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = if (tab == Tab.TEST_STRIP) FOOTER + 8.dp else 0.dp),
                )
            }
        },
    )
}

@Composable
private fun WideStart(text: String, stop: Boolean, model: MainViewModel) =
    BigButton(text, stop, model, WIDE_BUTTON_HEIGHT, wideTextSize(text), stopSize = 140.dp)

@Composable
private fun ColumnScope.TestLeft(
    model: MainViewModel,
    settings: AppSettings,
    screen: ScreenState,
    plug: EnlargerState,
    test: StripTest?,
    gapEndsAt: Long?,
    busy: Boolean,
) {
    Spacer(Modifier.height(16.dp))
    if (test != null && !test.running) {
        val picked = pickedSeconds(test, screen)
        if (picked == null) {
            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) { Label(pickTitle(test), 38.dp) }
        } else {
            Label(pickTitle(test), 38.dp)
            BigTime(picked, Modifier.fillMaxWidth().weight(1f))
        }
        WideAction(useText(test, picked), model::usePickedStrip, enabled = picked != null)
    } else {
        val seconds = stripRows(settings, test)[test?.fired ?: 0].firingSeconds
        StripHeading(settings, plug, test, gapEndsAt)
        BigTime(
            shownSeconds(model, plug) ?: seconds,
            Modifier.fillMaxWidth().weight(1f),
            countdown = gapSeconds(model, gapEndsAt)?.toString(),
        )
        WideStart("START ${ExposureTiming.formatSeconds(seconds)} s", busy, model)
    }
}

@Composable
private fun ColumnScope.TestRight(
    model: MainViewModel,
    settings: AppSettings,
    screen: ScreenState,
    plug: EnlargerState,
    test: StripTest?,
    busy: Boolean,
) {
    StripTiles(model, settings, plug, test)
    Spacer(Modifier.height(12.dp))
    BoxWithConstraints(Modifier.weight(1f)) {
        val count = stripRows(settings, test).size
        val room = maxHeight - TABLE_HEADER
        val rowHeight = (room / count).coerceIn(40.dp, 92.dp)
        Column {
            StripTable(
                model, settings, screen, plug, test,
                rowHeight, min(room, rowHeight * count), min(34.dp, rowHeight * 0.5f),
            )
        }
    }
    Spacer(Modifier.height(12.dp))
    // Far from STOP. The place stays free while neither can be used.
    Box(Modifier.fillMaxWidth().height(FOOTER)) {
        if (test != null && !test.running) {
            DarkroomButton("NEW", 36.dp, model::newTest, Modifier.fillMaxSize(), enabled = !busy)
        } else if (test != null && test.fired > 0 && !busy) {
            DarkroomButton("END", 36.dp, model::endTest, Modifier.fillMaxSize())
        }
    }
}

@Composable
private fun ColumnScope.DevRight(model: MainViewModel, settings: AppSettings) {
    val dev by model.dev.collectAsStateWithLifecycle()
    val custom = settings.devSeconds !in PRESETS
    val setText = if (custom) ClockTime.format(settings.devSeconds) else "SET"
    val buttons = PRESETS.map { seconds ->
        Triple(ClockTime.format(seconds), settings.devSeconds == seconds) { model.setDevSeconds(seconds) }
    } + Triple(setText, custom) { model.open(Overlay.DEV_TIME) }
    buttons.chunked(2).forEach { pair ->
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            pair.forEach { (text, selected, onClick) ->
                DarkroomButton(
                    text, 40.dp, onClick, Modifier.weight(1f).height(110.dp),
                    filled = selected, enabled = !dev.running,
                )
            }
        }
        Spacer(Modifier.height(10.dp))
    }
    Spacer(Modifier.weight(1f))
    RepeatButton(model, settings.devRepeat, Modifier.fillMaxWidth())
}

/** Editor of one time: BASE of TEST and the developing time. */
@Composable
internal fun WidePanel(
    title: String,
    model: MainViewModel,
    screen: ScreenState,
    time: @Composable (Modifier) -> Unit,
    controls: @Composable ColumnScope.() -> Unit,
) {
    WidePanes(
        Modifier.fillMaxSize().background(Darkroom.Black).blockTouches(),
        left = {
            Label(title, 34.dp, Modifier.padding(top = 8.dp))
            time(Modifier.weight(1f))
            WideAction("DONE", model::close)
        },
        right = {
            // The controls stay where they are in PRINT.
            Spacer(Modifier.height(88.dp))
            Box(Modifier.weight(1f)) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, content = controls)
                screen.limitNotice?.let { DarkroomBanner(it, Modifier.align(Alignment.BottomCenter)) }
            }
        },
    )
}

@Composable
internal fun WideEmergencyOff(model: MainViewModel) {
    WidePanes(
        Modifier.fillMaxSize().background(Darkroom.Black).blockTouches(),
        left = {
            Column(
                Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterVertically),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Label("STOP FAILED", 90.dp)
                Label(
                    "THE ENLARGER MAY BE ON.\nSTILL SENDING OFF.\nUNPLUG IT IF IT STAYS LIT.",
                    36.dp, align = TextAlign.Center, maxLines = 4,
                )
            }
            // In the place of STOP.
            WideAction("OFF", model::stop)
        },
        right = {
            // Far from OFF, which is tapped in a hurry.
            DarkroomButton("LIGHT IS OFF", 36.dp, model::lightIsOff, Modifier.fillMaxWidth().height(110.dp))
        },
    )
}
