package cz.kubav.darkroomtimer.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.LocalOverscrollFactory
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cz.kubav.darkroomtimer.core.ClockTime
import cz.kubav.darkroomtimer.core.ExposureTiming
import cz.kubav.darkroomtimer.core.FStop
import cz.kubav.darkroomtimer.core.ScreenFit
import cz.kubav.darkroomtimer.core.StopStep
import cz.kubav.darkroomtimer.core.StripAnchor
import cz.kubav.darkroomtimer.core.StripMode
import cz.kubav.darkroomtimer.core.StripRow
import cz.kubav.darkroomtimer.core.StripSetup
import cz.kubav.darkroomtimer.core.StripTest
import cz.kubav.darkroomtimer.engine.EnlargerState
import cz.kubav.darkroomtimer.engine.Phase
import cz.kubav.darkroomtimer.engine.PlugLink
import cz.kubav.darkroomtimer.settings.AppSettings
import cz.kubav.darkroomtimer.settings.Tab
import cz.kubav.darkroomtimer.ui.components.ActionButton
import cz.kubav.darkroomtimer.ui.components.Corner
import cz.kubav.darkroomtimer.ui.components.DarkroomBanner
import cz.kubav.darkroomtimer.ui.components.DarkroomButton
import cz.kubav.darkroomtimer.ui.components.DarkroomDialog
import cz.kubav.darkroomtimer.ui.components.DarkroomKeypad
import cz.kubav.darkroomtimer.ui.components.Label
import cz.kubav.darkroomtimer.ui.components.LocalShortScreen
import cz.kubav.darkroomtimer.ui.components.LocalWide
import cz.kubav.darkroomtimer.ui.components.SHORT_SCREEN
import cz.kubav.darkroomtimer.ui.components.StepButton
import cz.kubav.darkroomtimer.ui.components.StepSlider
import cz.kubav.darkroomtimer.ui.components.Triangle
import cz.kubav.darkroomtimer.ui.components.WIDE_BUTTON_HEIGHT
import cz.kubav.darkroomtimer.ui.components.WideAction
import cz.kubav.darkroomtimer.ui.components.WidePanes
import cz.kubav.darkroomtimer.ui.components.blockTouches
import cz.kubav.darkroomtimer.ui.components.fit
import cz.kubav.darkroomtimer.ui.theme.Darkroom
import kotlin.math.floor
import kotlinx.coroutines.delay

@Composable
fun DarkroomRoot(model: MainViewModel) {
    val settings by model.settings.collectAsStateWithLifecycle()
    val screen by model.screen.collectAsStateWithLifecycle()
    val plug by model.plug.collectAsStateWithLifecycle()

    // Back closes overlays and otherwise does nothing: leaving would show a bright launcher.
    BackHandler { model.close() }

    CompositionLocalProvider(LocalOverscrollFactory provides null) {
        BoxWithConstraints(
            Modifier
                .fillMaxSize()
                .background(Darkroom.Black)
                .windowInsetsPadding(WindowInsets.displayCutout),
        ) {
            // From pixels: maxWidth can lag behind when the density of the display changes.
            val density = LocalDensity.current
            val height = constraints.maxHeight / density.density
            val layout = ScreenFit.of(
                constraints.maxWidth / density.density, height,
                tablet = LocalConfiguration.current.smallestScreenWidthDp >= ScreenFit.TABLET_DP,
            )
            LaunchedEffect(layout.wide) { model.layoutChanged() }
            CompositionLocalProvider(
                LocalDensity provides Density(density.density * layout.scale, density.fontScale),
                LocalShortScreen provides ((height / layout.scale).dp < SHORT_SCREEN),
                LocalWide provides layout.wide,
            ) {
                Box(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = fit(8.dp, wide = 16.dp))) {
                    settings?.let { Screens(model, it, screen, plug) }
                }
            }
        }
    }
}

@Composable
private fun Screens(model: MainViewModel, settings: AppSettings, screen: ScreenState, plug: EnlargerState) {
    MainScreen(model, settings, screen, plug)
    when (screen.overlay) {
        Overlay.NONE -> Unit
        Overlay.SETTINGS -> SettingsScreen(model, settings, plug)
        Overlay.BASE -> BasePanel(model, settings, screen, plug)
        Overlay.TIME_KEYPAD -> TimeKeypad(model, settings)
        Overlay.STRIP_SETUP -> StripSetupSheet(model, settings.stripSetup, settings.baseSeconds)
        Overlay.STRIP_STEP -> StripStepKeypad(model, settings.stripSetup, settings.baseSeconds)
        Overlay.LEAVE_TEST -> LeaveTestDialog(model, plug)
        Overlay.DEV_TIME -> DevTimePanel(model, settings, screen)
        Overlay.DEV_KEYPAD -> DevKeypad(model, settings)
        Overlay.NEW_SIZE -> NewSizeScreen(model, settings, screen)
        Overlay.OLD_TIME -> OldTimeKeypad(model, screen)
        Overlay.PAPER -> PaperScreen(model, settings, screen)
        Overlay.PAPER_WIDTH -> PaperWidthKeypad(model, settings)
        Overlay.PAPER_HEIGHT -> PaperHeightKeypad(model, settings, screen)
        Overlay.CROP_SIDE -> CropKeypad(model, settings)
    }
    if (plug.phase == Phase.StopFailed) EmergencyOff(model)
}

internal val BIG_BUTTON_HEIGHT = 109.dp
internal val FOOTER_HEIGHT = 48.dp

/** TEST has a large second button, END or NEW, so START and STOP are lower there. */
private val TEST_BUTTON_HEIGHT = 92.dp
private val TEST_FOOTER_HEIGHT = 72.dp
private val TEST_FOOTER_GAP = 16.dp

/** SETTINGS shows its text from this width of the top row on; below it only the gear. */
private val SETTINGS_TEXT_WIDTH = 370.dp

/** The fraction glyphs are small for their font size. */
private val FRACTION_SIZE = 36.dp

/** Nothing can be exposed in these states, so the way to the plug settings is shown openly. */
internal val UNREACHABLE = setOf(PlugLink.OFFLINE, PlugLink.AUTH_ERROR, PlugLink.BAD_GEN1, PlugLink.NO_RELAY)

/** The main buttons of all modes overlap for the most part, so they can be found in the dark. */
@Composable
private fun MainScreen(
    model: MainViewModel,
    settings: AppSettings,
    screen: ScreenState,
    plug: EnlargerState,
) {
    val test by model.stripTest.collectAsStateWithLifecycle()
    val gapEndsAt by model.gapEndsAtMs.collectAsStateWithLifecycle()
    val busy = plug.stoppable || gapEndsAt != null
    if (LocalWide.current) {
        WideMainScreen(model, settings, screen, plug, test, gapEndsAt, busy)
        return
    }
    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
            StatusRow(
                model, plug,
                settingsEnabled = settings.tab == Tab.FOCUS || (!busy && plug.phase == Phase.Idle),
            )
            Spacer(Modifier.height(8.dp))
            Tabs(model, settings.tab)
            when (settings.tab) {
                Tab.FOCUS -> {
                    FocusPane(model, settings, plug)
                    FocusButton(model, plug)
                    Spacer(Modifier.height(FOOTER_HEIGHT))
                }
                Tab.TEST_STRIP -> {
                    TestStripPane(model, settings, screen, plug, test, gapEndsAt)
                    TestStripButtons(model, settings, screen, busy, test)
                }
                Tab.PRINT -> {
                    TimeControls(model, settings, screen, plug, inPrint = true)
                    val target = ExposureTiming.formatSeconds(model.targetSeconds(settings, screen))
                    BigButton("START $target s", plug.stoppable, model)
                    Spacer(Modifier.height(FOOTER_HEIGHT))
                }
                Tab.DEV -> DevPane(model, settings)
            }
        }
        // Above the main button and below the time: neither may be covered.
        Banners(
            model, screen, plug, hideOffline = test?.running == true || settings.tab == Tab.DEV,
            Modifier
                .align(Alignment.BottomCenter)
                .padding(
                    bottom = 8.dp + if (settings.tab == Tab.TEST_STRIP) {
                        TEST_BUTTON_HEIGHT + TEST_FOOTER_GAP + TEST_FOOTER_HEIGHT
                    } else {
                        BIG_BUTTON_HEIGHT + FOOTER_HEIGHT
                    },
                ),
        )
    }
}

/** While paper develops, the DEV tab shows the remaining time on the other screens. */
@Composable
internal fun Tabs(model: MainViewModel, selected: Tab) {
    val dev by model.dev.collectAsStateWithLifecycle()
    val elsewhere = selected != Tab.DEV
    val now = tickingNow(model, dev.running && elsewhere)
    BoxWithConstraints {
        Joined(
            listOf(
                Tab.FOCUS to "FOCUS",
                Tab.TEST_STRIP to "TEST",
                Tab.PRINT to "PRINT",
                Tab.DEV to if (dev.running && elsewhere) ClockTime.format(remainingSeconds(dev, now)) else "DEV",
            ),
            // Smaller only on phones narrower than 390 dp.
            selected, fit(71.dp, 60.dp, 72.dp), textSize = min(24.dp, maxWidth / 15), onSelect = model::selectTab,
            marked = Tab.DEV.takeIf { elsewhere && (dev.running || dev.finished) },
        )
    }
}

/** Joined buttons of which exactly one is active. [marked] is full red with a dot. */
@Composable
private fun <T> Joined(
    options: List<Pair<T, String>>,
    selected: T,
    height: Dp,
    enabled: Boolean = true,
    textSize: Dp = fit(17.dp, wide = 23.dp),
    marked: T? = null,
    onSelect: (T) -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(height)
            .clip(Corner)
            .border(1.5.dp, if (enabled) Darkroom.Dim else Darkroom.Off, Corner),
    ) {
        options.forEachIndexed { i, (value, text) ->
            val active = value == selected
            if (i > 0) {
                val line = if (enabled) Darkroom.Dim else Darkroom.Off
                Box(Modifier.width(1.5.dp).fillMaxHeight().background(line))
            }
            val fill = if (enabled) Darkroom.Red else Darkroom.Off
            Box(
                Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .background(if (active) fill else Darkroom.Black)
                    .clickable(null, null, enabled = enabled, role = Role.Tab) { onSelect(value) },
                contentAlignment = Alignment.Center,
            ) {
                val idleColor = if (enabled) Darkroom.Dim else Darkroom.Off
                val color = if (active) Darkroom.Black else if (value == marked) Darkroom.Red else idleColor
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (value == marked) {
                        Box(Modifier.size(8.dp).background(Darkroom.Red, CircleShape))
                        Spacer(Modifier.width(4.dp))
                    }
                    Label(text, textSize, color = color)
                }
            }
        }
    }
}

@Composable
internal fun StatusRow(model: MainViewModel, plug: EnlargerState, settingsEnabled: Boolean) = BoxWithConstraints(Modifier.fillMaxWidth()) {
    // On a narrow phone the text would cut PLUG OFFLINE short.
    val withText = LocalWide.current || maxWidth >= SETTINGS_TEXT_WIDTH
    var taps by remember { mutableStateOf(listOf<Long>()) }
    Row(
        Modifier
            .fillMaxWidth()
            .height(fit(52.dp, 44.dp, 60.dp))
            .pointerInput(model) {
                detectTapGestures(
                    onTap = {
                        val now = model.now()
                        taps = taps.filter { now - it < 700 } + now
                        if (taps.size >= 3) {
                            taps = emptyList()
                            model.rescueBrightness()
                        }
                    },
                )
            },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val boxed = plug.leftStatus == "SIMULATED"
        val dot = if (plug.link == PlugLink.OK) Darkroom.Red else Darkroom.Off
        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(8.dp).background(dot, CircleShape))
            Spacer(Modifier.width(8.dp))
            Label(
                plug.leftStatus, fit(14.dp, wide = 20.dp),
                if (boxed) {
                    Modifier.border(1.dp, Darkroom.Red).padding(horizontal = 8.dp, vertical = 3.dp)
                } else {
                    Modifier
                },
                color = if (boxed) Darkroom.Red else Darkroom.Dim,
            )
        }
        SettingsButton(model, settingsEnabled, withText)
        val calm = plug.rightStatus == "ENLARGER OFF"
        Label(
            plug.rightStatus, fit(14.dp, wide = 20.dp), Modifier.weight(1f),
            if (calm) Darkroom.Dim else Darkroom.Red, TextAlign.End,
        )
    }
}

@Composable
private fun SettingsButton(model: MainViewModel, enabled: Boolean, withText: Boolean) {
    val color = if (enabled) Darkroom.Red else Darkroom.Off
    Row(
        Modifier
            .fillMaxHeight()
            .clip(Corner)
            .border(fit(2.dp, wide = 2.5.dp), color, Corner)
            .pointerInput(model) {
                val open: (Offset) -> Unit = { model.open(Overlay.SETTINGS) }
                detectTapGestures(onLongPress = open, onTap = open)
            }
            .semantics {
                role = Role.Button
                if (!withText) contentDescription = "SETTINGS"
                onClick { model.open(Overlay.SETTINGS); true }
            }
            .padding(horizontal = if (withText) fit(13.dp, wide = 20.dp) else 18.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Canvas(Modifier.size(fit(if (withText) 24.dp else 28.dp, wide = 32.dp))) { gear(color) }
        if (withText) {
            Spacer(Modifier.width(fit(8.dp, wide = 12.dp)))
            Label("SETTINGS", fit(17.dp, wide = 23.dp), color = color)
        }
    }
}

/** A ring with eight teeth. */
private fun DrawScope.gear(color: Color) {
    val outer = size.minDimension / 2
    val line = outer * 0.24f
    val ring = outer * 0.62f
    drawCircle(color, ring, style = Stroke(line))
    repeat(8) {
        rotate(45f * it) {
            drawLine(color, Offset(center.x, 0f), Offset(center.x, outer - ring), strokeWidth = outer * 0.32f)
        }
    }
}

@Composable
internal fun BigTime(seconds: Double, modifier: Modifier, countdown: String? = null) {
    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        val digits = countdown ?: ExposureTiming.formatSeconds(seconds)
        val color = if (countdown != null) Darkroom.Dim else Darkroom.Red
        // Sized for at least four characters so the countdown does not jump about.
        val ems = 0.60f * (maxOf(digits.length, 4) - 1) + 0.30f + 0.26f
        val size = min(maxHeight * 0.80f, maxWidth / ems)
        Row {
            Label(digits, size, Modifier.alignByBaseline(), color)
            Label("s", size * 0.3f, Modifier.alignByBaseline().padding(start = 6.dp), color)
        }
    }
}

/** Remaining time while something runs, or null when idle. */
@Composable
internal fun shownSeconds(model: MainViewModel, plug: EnlargerState): Double? {
    var now by remember { mutableLongStateOf(model.now()) }
    val phase = plug.phase
    LaunchedEffect(phase) {
        while (phase is Phase.CountIn || phase is Phase.Exposing) {
            now = model.now()
            delay(33)
        }
    }
    return when (phase) {
        is Phase.CountIn -> ((phase.endsAtMs - now) / 1000.0).coerceIn(0.0, 4.0)
        is Phase.Starting -> phase.targetSeconds
        is Phase.Exposing -> (phase.targetSeconds - (now - phase.startedAtMs) / 1000.0)
            .coerceIn(0.0, phase.targetSeconds)
        is Phase.Verifying -> 0.0
        else -> null
    }
}

// region TIME, shared by PRINT and the BASE panel

@Composable
internal fun ColumnScope.TimeControls(
    model: MainViewModel,
    settings: AppSettings,
    screen: ScreenState,
    plug: EnlargerState,
    inPrint: Boolean,
) {
    if (!LocalWide.current) {
        MainTime(model, settings, screen, plug, inPrint, Modifier.weight(1f))
    }
    TimeButtons(model, settings, screen, plug, inPrint)
}

/** Counts down in PRINT; the BASE panel shows the base time. */
@Composable
internal fun MainTime(
    model: MainViewModel,
    settings: AppSettings,
    screen: ScreenState,
    plug: EnlargerState,
    inPrint: Boolean,
    modifier: Modifier,
) {
    val seconds = if (inPrint) {
        shownSeconds(model, plug) ?: model.targetSeconds(settings, screen)
    } else {
        settings.baseSeconds
    }
    BigTime(
        seconds,
        modifier.fillMaxWidth().pointerInput(model) {
            detectTapGestures(onLongPress = { model.open(Overlay.TIME_KEYPAD) })
        },
    )
}

@Composable
private fun TimeButtons(
    model: MainViewModel,
    settings: AppSettings,
    screen: ScreenState,
    plug: EnlargerState,
    inPrint: Boolean,
) {
    val idle = !plug.stoppable
    Joined(
        listOf(true to "LINEAR", false to "F-STOP"), settings.linear, fit(48.dp, 44.dp, 64.dp),
        enabled = idle, onSelect = model::selectLinear,
    )
    Spacer(Modifier.height(fit(10.dp, 6.dp, 20.dp)))
    val withOffset = inPrint && !settings.linear
    val entry = if (withOffset) {
        "BASE ${ExposureTiming.formatSeconds(settings.baseSeconds)} s · EDIT"
    } else {
        "ENTER TIME"
    }
    DarkroomButton(
        entry, fit(21.dp, wide = 28.dp), { model.open(Overlay.TIME_KEYPAD) },
        Modifier.fillMaxWidth().height(fit(48.dp, 44.dp, 72.dp)), enabled = idle,
    )
    Spacer(Modifier.height(fit(10.dp, 6.dp, 20.dp)))
    val stepSize = Modifier.size(fit(112.dp, wide = 190.dp), fit(112.dp, 92.dp, 220.dp))
    Row(verticalAlignment = Alignment.CenterVertically) {
        // Whole stops race to the limit, so they repeat more slowly than tenths of a second.
        val first = if (settings.linear && !screen.coarseLinearStep) 160L else 350L
        val fastest = if (settings.linear && !screen.coarseLinearStep) 40L else 150L
        val time = { direction: Int ->
            model.steppedSeconds(settings, screen, direction, inPrint)
                ?.let { "${ExposureTiming.formatSeconds(it)} s" }
        }
        StepButton("−", { model.adjust(-1) }, stepSize, idle, first, fastest, time(-1))
        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
            if (withOffset) {
                Label("OFFSET", fit(14.dp, wide = 21.dp), color = Darkroom.Dim)
                Label(FStop.formatOffset(screen.offsetUnits), fit(32.dp, wide = 46.dp))
            } else {
                val step = when {
                    !settings.linear -> "±${settings.step.label} STOP"
                    screen.coarseLinearStep -> "±1.0 s"
                    else -> "±0.1 s"
                }
                Label("CHANGE", fit(14.dp, wide = 21.dp), color = Darkroom.Dim)
                Label(step, fit(24.dp, wide = 32.dp))
            }
        }
        StepButton("+", { model.adjust(1) }, stepSize, idle, first, fastest, time(1))
    }
    Spacer(Modifier.height(fit(8.dp, 4.dp, 24.dp)))
    Label("STEP OF − AND +", fit(14.dp, wide = 20.dp), color = Darkroom.Dim)
    Spacer(Modifier.height(fit(4.dp, wide = 10.dp)))
    if (settings.linear) {
        Choices(
            listOf(false to "0.1 s", true to "1.0 s"),
            screen.coarseLinearStep, onSelect = model::selectLinearStep,
        )
    } else {
        Choices(StopStep.entries.map { it to it.label }, settings.step, FRACTION_SIZE, onSelect = model::selectStep)
    }
    Spacer(Modifier.height(fit(12.dp, 8.dp)))
}

/** BASE of TEST STRIP. DONE sits where the main button is. */
@Composable
private fun BasePanel(
    model: MainViewModel,
    settings: AppSettings,
    screen: ScreenState,
    plug: EnlargerState,
) {
    if (LocalWide.current) {
        WidePanel(
            "BASE TIME", model, screen,
            time = { MainTime(model, settings, screen, plug, inPrint = false, it) },
            controls = { TimeControls(model, settings, screen, plug, inPrint = false) },
        )
        return
    }
    Box(Modifier.fillMaxSize().background(Darkroom.Black).blockTouches()) {
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
            Label("BASE TIME", 24.dp, Modifier.padding(top = 16.dp))
            TimeControls(model, settings, screen, plug, inPrint = false)
            ActionButton(
                "DONE", 42.dp, model::close,
                Modifier.fillMaxWidth().height(BIG_BUTTON_HEIGHT),
            )
            Spacer(Modifier.height(FOOTER_HEIGHT))
        }
        screen.limitNotice?.let {
            DarkroomBanner(
                it,
                Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = BIG_BUTTON_HEIGHT + FOOTER_HEIGHT + 8.dp),
            )
        }
    }
}

@Composable
internal fun <T> Choices(
    options: List<Pair<T, String>>,
    selected: T,
    size: Dp = if (options.any { it.second.length > 5 }) fit(17.dp, wide = 24.dp) else fit(24.dp, wide = 32.dp),
    enabled: (T) -> Boolean = { true },
    onSelect: (T) -> Unit,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        options.forEach { (value, text) ->
            DarkroomButton(
                text, size, { onSelect(value) },
                Modifier.weight(1f).height(fit(56.dp, 48.dp, 80.dp)), filled = value == selected, enabled = enabled(value),
            )
        }
    }
}

// endregion
// region TEST STRIP

@Composable
private fun ColumnScope.TestStripPane(
    model: MainViewModel,
    settings: AppSettings,
    screen: ScreenState,
    plug: EnlargerState,
    test: StripTest?,
    gapEndsAt: Long?,
) {
    val rows = stripRows(settings, test)
    val picking = test != null && !test.running
    val next = test?.fired ?: 0

    Spacer(Modifier.height(8.dp))
    StripTiles(model, settings, plug, test)
    Spacer(Modifier.height(fit(8.dp, 4.dp)))
    if (picking) {
        Label(pickTitle(test), 18.dp, Modifier.height(26.dp))
    } else {
        StripHeading(settings, plug, test, gapEndsAt)
    }
    val minTime = fit(MIN_TIME_HEIGHT, 64.dp)
    BoxWithConstraints(Modifier.weight(1f)) {
        val space = maxHeight - TABLE_HEADER
        val room = if (picking) space else space - minTime
        val rowHeight = when {
            // Large rows to tap, smaller ones before the table has to scroll.
            picking -> (room / rows.size).coerceIn(52.dp, 68.dp)
            else -> (room / rows.size).coerceIn(34.dp, 40.dp)
        }
        val fitting = room / rowHeight
        val tableHeight = when {
            fitting >= rows.size -> rowHeight * rows.size
            picking -> room
            // Half a row at the edge shows that there are more.
            else -> rowHeight * (floor(fitting - 0.5f).coerceAtLeast(1f) + 0.5f)
        }
        Column {
            if (!picking) {
                BigTime(
                    shownSeconds(model, plug) ?: rows[next].firingSeconds,
                    Modifier.fillMaxWidth().weight(1f),
                    countdown = gapSeconds(model, gapEndsAt)?.toString(),
                )
            }
            StripTable(model, settings, screen, plug, test, rowHeight, tableHeight, if (picking) 23.dp else 20.dp)
        }
    }
    Spacer(Modifier.height(8.dp))
}

internal fun stripRows(settings: AppSettings, test: StripTest?): List<StripRow> =
    StripTest.rows(test?.baseSeconds ?: settings.baseSeconds, test?.setup ?: settings.stripSetup)

internal fun pickTitle(test: StripTest) = when {
    test.complete -> "PICK THE BEST STRIP"
    test.fired == 0 -> "TEST STOPPED"
    else -> "TEST STOPPED · PICK A STRIP"
}

/** BASE and the setup, each opens its editor. */
@Composable
internal fun StripTiles(model: MainViewModel, settings: AppSettings, plug: EnlargerState, test: StripTest?) {
    val setup = test?.setup ?: settings.stripSetup
    val base = test?.baseSeconds ?: settings.baseSeconds
    val editable = test == null && !plug.stoppable
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Tile(1f, "BASE", "${ExposureTiming.formatSeconds(base)} s", editable) {
            model.open(Overlay.BASE)
        }
        Tile(2f, if (setup.auto) "${setup.mode} · AUTO" else setup.mode.name, setup.summary(base), editable) {
            model.open(Overlay.STRIP_SETUP)
        }
    }
}

/** What to do with the paper, and which strip comes next. */
@Composable
internal fun StripHeading(settings: AppSettings, plug: EnlargerState, test: StripTest?, gapEndsAt: Long?) {
    val rows = stripRows(settings, test)
    val next = test?.fired ?: 0
    // Before the first strip the same line says why the test cannot start.
    val problem = if (test == null) {
        StripTest.problem(settings.baseSeconds, settings.stripSetup, settings.relayOffsetMs)
    } else {
        null
    }
    val hint = test?.cardHint?.takeIf { !plug.stoppable }
    val size = if (hint != null) fit(20.dp, wide = 40.dp) else fit(17.dp, wide = 30.dp)
    Label(hint ?: problem ?: " ", size, Modifier.height(fit(26.dp, wide = 56.dp)))
    val target = ExposureTiming.formatSeconds(rows[next].targetSeconds)
    val place = "STRIP ${next + 1}/${rows.size}"
    Label(
        if (gapEndsAt != null) "LAMP OFF · $place IN" else "$place · TARGET $target s",
        fit(15.dp, wide = 24.dp), color = Darkroom.Dim,
    )
}

/** The strips with a header; scrolls when [tableHeight] cannot hold all rows. */
@Composable
internal fun StripTable(
    model: MainViewModel,
    settings: AppSettings,
    screen: ScreenState,
    plug: EnlargerState,
    test: StripTest?,
    rowHeight: Dp,
    tableHeight: Dp,
    textSize: Dp,
) {
    val setup = test?.setup ?: settings.stripSetup
    val rows = stripRows(settings, test)
    val picking = test != null && !test.running
    val next = test?.fired ?: 0
    val cumulative = setup.mode == StripMode.CUMULATIVE
    StripCells(
        if (setup.linear) "STEP" else "STOP", "TOTAL", if (cumulative) "DELTA" else "",
        fit(13.dp, wide = 17.dp), Darkroom.Dim, Modifier.height(TABLE_HEADER),
    )
    val scroll = rememberScrollState()
    val density = LocalDensity.current
    // Also after START, in case the user has scrolled away from the current strip.
    LaunchedEffect(next, picking, plug.stoppable, tableHeight) {
        val middle = rowHeight * next - (tableHeight - rowHeight) / 2
        scroll.animateScrollTo(if (picking) 0 else with(density) { middle.roundToPx() }.coerceAtLeast(0))
    }
    Column(Modifier.height(tableHeight).verticalScroll(scroll)) {
        rows.forEachIndexed { i, row ->
            val picked = picking && screen.pickedStrip == i
            val color = when {
                picked -> Darkroom.Black
                // Never exposed, so it cannot be picked.
                picking && i >= next -> Darkroom.Off
                else -> Darkroom.Red
            }
            val last = when {
                !picking && i < next -> "DONE"
                picking && i >= next -> "–"
                cumulative && i > 0 -> "+${ExposureTiming.formatSeconds(row.firingSeconds)} s"
                else -> ""
            }
            Box(
                Modifier
                    .height(rowHeight)
                    .padding(vertical = if (picking) 2.dp else 0.dp)
                    .fillMaxWidth()
                    .clip(Corner)
                    .background(if (picked) Darkroom.Red else Darkroom.Black)
                    .then(
                        when {
                            picking && i < next -> Modifier
                                .border(1.5.dp, Darkroom.Dim, Corner)
                                .clickable(null, null, role = Role.Button) { model.pickStrip(i) }
                            !picking && i == next -> Modifier.border(2.dp, Darkroom.Red, Corner)
                            else -> Modifier
                        },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                StripCells(
                    row.label,
                    "${ExposureTiming.formatSeconds(row.targetSeconds)} s",
                    last, textSize, color,
                    marker = !picking && i == next,
                )
            }
        }
    }
}

private val TABLE_HEADER = 20.dp

/** The countdown stays readable; a longer table scrolls. */
private val MIN_TIME_HEIGHT = 80.dp

/** Seconds of darkness left before AUTO fires the next strip. */
@Composable
internal fun gapSeconds(model: MainViewModel, endsAt: Long?): Long? {
    val now = tickingNow(model, endsAt != null)
    return endsAt?.let { ((it - now + 999) / 1000).coerceAtLeast(0) }
}

@Composable
private fun StripCells(
    stop: String,
    total: String,
    last: String,
    size: Dp,
    color: Color,
    modifier: Modifier = Modifier,
    marker: Boolean = false,
) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Label(if (marker) "▶" else "", fit(14.dp, wide = 18.dp), Modifier.width(26.dp), color, TextAlign.Center)
        Label(stop, size, Modifier.weight(1f), color)
        Label(total, size, Modifier.weight(1.2f), color, TextAlign.Center)
        Label(last, size, Modifier.weight(1.2f).padding(end = 12.dp), color, TextAlign.End)
    }
}

@Composable
private fun RowScope.Tile(weight: Float, name: String, value: String, enabled: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .weight(weight)
            .height(fit(72.dp, 60.dp))
            .clip(Corner)
            .border(1.5.dp, if (enabled) Darkroom.Dim else Darkroom.Off, Corner)
            .clickable(null, null, enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        val color = if (enabled) Darkroom.Red else Darkroom.Dim
        Column(Modifier.padding(end = 18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Label(name, fit(13.dp, wide = 17.dp), color = Darkroom.Dim)
            Label(value, fit(18.dp, wide = 24.dp), color = color)
        }
        Triangle(color, Modifier.align(Alignment.CenterEnd).padding(end = 8.dp))
    }
}

@Composable
private fun TestStripButtons(
    model: MainViewModel,
    settings: AppSettings,
    screen: ScreenState,
    busy: Boolean,
    test: StripTest?,
) {
    if (test == null || test.running) {
        val rows = StripTest.rows(
            test?.baseSeconds ?: settings.baseSeconds, test?.setup ?: settings.stripSetup,
        )
        val seconds = ExposureTiming.formatSeconds(rows[test?.fired ?: 0].firingSeconds)
        BigButton("START $seconds s", busy, model, TEST_BUTTON_HEIGHT)
        if (test != null && test.fired > 0 && !busy) {
            TestFooter("END", model::endTest)
        } else {
            Spacer(Modifier.height(TEST_FOOTER_GAP + TEST_FOOTER_HEIGHT))
        }
    } else {
        val picked = pickedSeconds(test, screen)
        ActionButton(
            useText(test, picked), 27.dp, model::usePickedStrip,
            Modifier.fillMaxWidth().height(TEST_BUTTON_HEIGHT), enabled = picked != null,
        )
        TestFooter("NEW", model::newTest, enabled = !busy)
    }
}

internal fun pickedSeconds(test: StripTest, screen: ScreenState): Double? =
    screen.pickedStrip?.let { test.rows.getOrNull(it) }?.targetSeconds

internal fun useText(test: StripTest, picked: Double?) = when {
    picked != null -> "USE ${ExposureTiming.formatSeconds(picked)} s IN PRINT"
    test.fired == 0 -> "NO FINISHED STRIP"
    else -> "TAP THE BEST STRIP"
}

/** END and NEW share this place. Always smaller than STOP. */
@Composable
private fun TestFooter(text: String, onClick: () -> Unit, enabled: Boolean = true) {
    Spacer(Modifier.height(TEST_FOOTER_GAP))
    DarkroomButton(
        text, 32.dp, onClick,
        Modifier.fillMaxWidth().height(TEST_FOOTER_HEIGHT), enabled = enabled,
    )
}

@Composable
private fun StripSetupSheet(model: MainViewModel, setup: StripSetup, baseSeconds: Double) {
    val scroll = rememberScrollState()
    var autoTaps by remember { mutableIntStateOf(0) }
    LaunchedEffect(autoTaps) {
        if (autoTaps == 0) return@LaunchedEffect
        // DARK PAUSE is the last group; it has a size only after the next frame.
        withFrameNanos {}
        scroll.animateScrollTo(scroll.maxValue)
    }
    val layout: @Composable () -> Unit = {
            Column {
                Row(Modifier.fillMaxWidth()) {
                    Label("STRIPS", 17.dp, Modifier.alignByBaseline())
                    Label("${setup.count}", 60.dp, Modifier.alignByBaseline().padding(start = 12.dp))
                    Spacer(Modifier.weight(1f))
                    val longest = StripTest.longest(baseSeconds, setup)
                    Label(
                        "LONGEST ${ExposureTiming.formatSeconds(longest)} s", 17.dp,
                        Modifier.alignByBaseline(),
                    )
                }
                StepSlider(
                    "Number of strips", StripSetup.COUNTS, setup.count,
                    { count -> model.editStrip { it.copy(count = count) } },
                )
                // As wide as the thumb, so the numbers sit under the ends of the line.
                Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                    for (end in listOf(StripSetup.COUNTS.first, StripSetup.COUNTS.last)) {
                        Label("$end", 14.dp, Modifier.width(48.dp), Darkroom.Dim, TextAlign.Center)
                    }
                }
            }
            if (setup.linear) {
                SetupGroup("STEP BETWEEN STRIPS (SECONDS)")
                val selected = when {
                    setup.stepIsBase -> LinearStep.BASE
                    setup.linearStep == 1.0 -> LinearStep.ONE
                    setup.linearStep == 2.0 -> LinearStep.TWO
                    else -> LinearStep.SET
                }
                val own = if (selected == LinearStep.SET) setup.stepLabel(baseSeconds) else "SET"
                Choices(
                    listOf(
                        LinearStep.BASE to "BASE", LinearStep.ONE to "1 s",
                        LinearStep.TWO to "2 s", LinearStep.SET to own,
                    ),
                    selected, fit(24.dp, wide = 30.dp),
                ) { step ->
                    when (step) {
                        LinearStep.BASE -> model.editStrip { it.copy(stepIsBase = true) }
                        LinearStep.ONE -> model.editStrip { it.copy(stepIsBase = false, linearStep = 1.0) }
                        LinearStep.TWO -> model.editStrip { it.copy(stepIsBase = false, linearStep = 2.0) }
                        LinearStep.SET -> model.open(Overlay.STRIP_STEP)
                    }
                }
            } else {
                SetupGroup("STEP BETWEEN STRIPS (STOPS)")
                Choices(StopStep.entries.map { it to it.label }, setup.step, FRACTION_SIZE) { step ->
                    model.editStrip { it.copy(step = step) }
                }
            }
            SetupGroup("BASE IS")
            val middleFits = setup.middleFits(baseSeconds)
            Choices(
                listOf(
                    StripAnchor.UPWARD to "STRIP 1",
                    StripAnchor.CENTERED to if (setup.count % 2 == 1) "THE MIDDLE STRIP" else "STRIP ${setup.middleStrip}",
                ),
                if (middleFits) setup.anchor else StripAnchor.UPWARD,
                enabled = { it == StripAnchor.UPWARD || middleFits },
            ) { anchor ->
                // Without a choice STRIP 1 is no decision: the stored one comes back when it fits.
                if (middleFits) model.editStrip { it.copy(anchor = anchor) }
            }
    }
    val exposures: @Composable () -> Unit = {
            SetupGroup("EXPOSURES")
            Choices(StripMode.entries.map { it to it.name }, setup.mode) { mode ->
                model.editStrip { it.copy(mode = mode) }
            }
            Label(
                if (setup.mode == StripMode.CUMULATIVE) {
                    "COVER ONE MORE STRIP AFTER EVERY EXPOSURE"
                } else {
                    "UNCOVER ONLY ONE STRIP FOR EVERY EXPOSURE"
                },
                fit(13.dp, wide = 18.dp), Modifier.fillMaxWidth(), Darkroom.Dim, TextAlign.Center, maxLines = 2,
            )
            SetupGroup("STARTING THE STRIPS")
            Choices(listOf(false to "MANUAL", true to "AUTO"), setup.auto) { auto ->
                model.editStrip { it.copy(auto = auto) }
                if (auto) autoTaps++
            }
            if (setup.auto) {
                SetupGroup("DARK PAUSE BETWEEN STRIPS (SECONDS)")
                // Two rows of large buttons where there is room.
                StripSetup.GAPS.chunked(if (LocalWide.current) 3 else StripSetup.GAPS.size).forEach { gaps ->
                    Choices(gaps.map { it to "$it" }, setup.gapSeconds) { gap ->
                        model.editStrip { it.copy(gapSeconds = gap) }
                    }
                }
            }
    }
    val sheet = Modifier.fillMaxSize().background(Darkroom.Black).blockTouches()
    val spacing = Arrangement.spacedBy(fit(10.dp, wide = 14.dp))
    if (LocalWide.current) {
        WidePanes(
            sheet,
            left = {
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), spacing) { layout() }
                Spacer(Modifier.height(16.dp))
                WideAction("DONE", model::close)
            },
            right = {
                Column(Modifier.weight(1f).verticalScroll(scroll), spacing) { exposures() }
            },
        )
        return
    }
    Column(sheet) {
        // Scrolls on small phones; DONE stays in sight.
        Column(Modifier.weight(1f).verticalScroll(scroll), spacing) {
            layout()
            exposures()
        }
        Spacer(Modifier.height(18.dp))
        ActionButton("DONE", 34.dp, model::close, Modifier.fillMaxWidth().height(72.dp))
    }
}

private enum class LinearStep { BASE, ONE, TWO, SET }

@Composable
private fun StripStepKeypad(model: MainViewModel, setup: StripSetup, baseSeconds: Double) {
    val low = StripSetup.MIN_LINEAR_STEP
    val high = StripSetup.MAX_LINEAR_STEP
    DarkroomKeypad(
        title = "STEP BETWEEN STRIPS",
        unit = "s",
        hint = "PREV ${setup.stepLabel(baseSeconds)}",
        range = "RANGE $low–${high.toInt()} s",
        maxLength = 4,
        isValid = { text ->
            val value = text.toDoubleOrNull()
            value != null && value in low..high && text.substringAfter('.', "").length <= 1
        },
        onConfirm = { model.setStripStep(it.toDouble()) },
        onDismiss = model::close,
    )
}

@Composable
private fun SetupGroup(title: String) {
    Label(title, fit(14.dp, wide = 19.dp), Modifier.padding(top = 8.dp), color = Darkroom.Dim)
}

// endregion

/**
 * START has a thin outline, STOP a thick one, larger text and a square: they cannot be confused.
 * STOP fires on touch-down, START on release.
 */
@Composable
internal fun BigButton(
    startText: String,
    stop: Boolean,
    model: MainViewModel,
    height: Dp = BIG_BUTTON_HEIGHT,
    textSize: Dp = 42.dp,
    stopSize: Dp = 64.dp,
) {
    var pressed by remember { mutableStateOf(false) }
    val isStop by rememberUpdatedState(stop)
    val fill = if (pressed) Darkroom.Dark else Darkroom.Black
    Box(
        Modifier
            .fillMaxWidth()
            .height(height)
            .clip(Corner)
            .background(fill)
            .border(if (stop) fit(6.dp, wide = 10.dp) else fit(3.dp, wide = 5.dp), Darkroom.Red, Corner)
            .pointerInput(model) {
                awaitEachGesture {
                    awaitFirstDown()
                    pressed = true
                    if (isStop) {
                        model.stop()
                        waitForUpOrCancellation()
                    } else if (waitForUpOrCancellation() != null) {
                        model.mainButton()
                    }
                    pressed = false
                }
            }
            .semantics {
                role = Role.Button
                onClick { model.mainButton(); true }
            },
        contentAlignment = Alignment.Center,
    ) {
        if (stop) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(stopSize * 0.625f).background(Darkroom.Red))
                Spacer(Modifier.width(stopSize * 0.28f))
                Label("STOP", stopSize)
            }
        } else {
            Label(startText, textSize)
        }
    }
}

// region FOCUS

private fun EnlargerState.lit() =
    phase == Phase.Focus || (phase == Phase.Idle && output == true)

/** ON and OFF are what the plug confirmed, never just the tap. */
@Composable
internal fun ColumnScope.FocusPane(model: MainViewModel, settings: AppSettings, plug: EnlargerState) {
    val counting = plug.phase == Phase.Focus
    val now = tickingNow(model, counting)
    Column(
        Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Label(
            when (plug.output) {
                true -> "ON"
                false -> "OFF"
                null -> "?"
            },
            fit(120.dp, wide = 250.dp), color = if (plug.output == true) Darkroom.Red else Darkroom.Off,
        )
        val seconds = ((plug.focusEndsAtMs - now + 999) / 1000).coerceAtLeast(0)
        Label(
            if (counting) "AUTO OFF IN $seconds s" else "AUTO OFF AFTER ${settings.focusTimeoutSeconds} s",
            if (counting) fit(24.dp, wide = 40.dp) else fit(18.dp, wide = 32.dp), color = if (counting) Darkroom.Red else Darkroom.Dim,
        )
    }
}

@Composable
internal fun FocusButton(model: MainViewModel, plug: EnlargerState) {
    val lit = plug.lit()
    DarkroomButton(
        text = if (lit) "TURN OFF" else if (plug.stoppable) "WAIT" else "TURN ON",
        textSize = fit(42.dp, wide = 100.dp),
        onClick = { if (plug.stoppable) model.stop() else model.toggleFocus() },
        modifier = Modifier.fillMaxWidth().height(fit(BIG_BUTTON_HEIGHT, wide = WIDE_BUTTON_HEIGHT)),
        filled = lit,
        outline = Darkroom.Red,
        outlineWidth = fit(3.dp, wide = 5.dp),
    )
}

// endregion


@Composable
internal fun Banners(
    model: MainViewModel,
    screen: ScreenState,
    plug: EnlargerState,
    hideOffline: Boolean,
    modifier: Modifier,
) {
    val notice = plug.notice
    LaunchedEffect(notice?.id) {
        if (notice != null) {
            delay(4000)
            model.dismissNotice(notice.id)
        }
    }
    LaunchedEffect(screen.limitNotice) {
        if (screen.limitNotice != null) {
            delay(2500)
            model.clearLimit()
        }
    }
    val idle = plug.phase == Phase.Idle
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        when {
            plug.checkPaper && idle ->
                DarkroomBanner("CHECK PAPER", action = "OK", onAction = model::acknowledgePaper)
            plug.link == PlugLink.AUTO_TIMER_ON -> DarkroomBanner(
                "THE PLUG HAS ITS OWN AUTO TIMER",
                action = "DISABLE AUTO TIMERS",
                onAction = model::disableAutoTimers,
            )
            idle && plug.output == true ->
                DarkroomBanner("ENLARGER ON", action = "SWITCH OFF", onAction = model::stop)
            idle && !hideOffline && plug.link in UNREACHABLE -> DarkroomBanner(
                plug.leftStatus,
                action = "PLUG SETUP",
                onAction = { model.open(Overlay.SETTINGS) },
            )
        }
        (screen.limitNotice ?: notice?.text)?.let { DarkroomBanner(it) }
    }
}

@Composable
private fun EmergencyOff(model: MainViewModel) {
    if (LocalWide.current) {
        WideEmergencyOff(model)
        return
    }
    Column(
        Modifier.fillMaxSize().background(Darkroom.Black).blockTouches(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Label("STOP FAILED", 44.dp)
            Label(
                "THE ENLARGER MAY BE ON.\nSTILL SENDING OFF.\nUNPLUG IT IF IT STAYS LIT.",
                20.dp, align = TextAlign.Center, maxLines = 4,
            )
        }
        // Far from OFF, which is tapped in a hurry.
        DarkroomButton(
            "LIGHT IS OFF", 24.dp, model::lightIsOff,
            Modifier.fillMaxWidth().height(72.dp),
        )
        Spacer(Modifier.height(48.dp))
        // In the place of STOP.
        ActionButton(
            "OFF", 64.dp, model::stop,
            Modifier.fillMaxWidth().height(BIG_BUTTON_HEIGHT),
        )
        Spacer(Modifier.height(FOOTER_HEIGHT))
    }
}

@Composable
private fun LeaveTestDialog(model: MainViewModel, plug: EnlargerState) {
    val gap by model.gapEndsAtMs.collectAsStateWithLifecycle()
    DarkroomDialog("TEST STRIP IS NOT FINISHED", model::close, dismissText = "STAY") {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Label(
                if (plug.stoppable) {
                    "THE ENLARGER IS ON.\nENDING THE TEST SWITCHES IT OFF."
                } else if (gap != null) {
                    "AUTO KEEPS RUNNING UNTIL YOU END IT."
                } else {
                    "FINISHED STRIPS STAY SAVED."
                },
                16.dp, Modifier.fillMaxWidth(), Darkroom.Dim, TextAlign.Center, maxLines = 3,
            )
            ActionButton(
                "END TEST STRIP", 30.dp, model::endTestAndLeave,
                Modifier.fillMaxWidth().height(112.dp),
            )
        }
    }
}

@Composable
private fun TimeKeypad(model: MainViewModel, settings: AppSettings) {
    val inPrint = settings.tab == Tab.PRINT
    val low = ExposureTiming.MIN_BASE_SECONDS
    val high = ExposureTiming.maxBase(settings.linear)
    DarkroomKeypad(
        title = if (inPrint && settings.linear) "TIME" else "BASE TIME",
        unit = "s",
        hint = "PREV ${ExposureTiming.formatSeconds(settings.baseSeconds)} s",
        range = "RANGE $low–${high.toInt()} s",
        maxLength = 6,
        isValid = { text ->
            val value = text.toDoubleOrNull()
            value != null && value in low..high && text.substringAfter('.', "").length <= 2
        },
        onConfirm = { model.setTime(it.toDouble()) },
        onDismiss = model::close,
        more = "NEW PRINT\nSIZE" to model::openNewSize,
    )
}
