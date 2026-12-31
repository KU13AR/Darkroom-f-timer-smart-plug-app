package cz.kubav.darkroomtimer.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsPropertyReceiver
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cz.kubav.darkroomtimer.core.ClockTime
import cz.kubav.darkroomtimer.engine.DevState
import cz.kubav.darkroomtimer.settings.AppSettings
import cz.kubav.darkroomtimer.ui.components.ActionButton
import cz.kubav.darkroomtimer.ui.components.Corner
import cz.kubav.darkroomtimer.ui.components.DarkroomBanner
import cz.kubav.darkroomtimer.ui.components.DarkroomButton
import cz.kubav.darkroomtimer.ui.components.DarkroomKeypad
import cz.kubav.darkroomtimer.ui.components.Label
import cz.kubav.darkroomtimer.ui.components.LocalWide
import cz.kubav.darkroomtimer.ui.components.StepButton
import cz.kubav.darkroomtimer.ui.components.blockTouches
import cz.kubav.darkroomtimer.ui.components.fit
import cz.kubav.darkroomtimer.ui.theme.Darkroom
import kotlinx.coroutines.delay

internal val PRESETS = listOf(60, 90, 120)
private val DEV_STEPS = listOf(1, 5, 10, 30)

/** The current time, refreshed only while [active]. */
@Composable
internal fun tickingNow(model: MainViewModel, active: Boolean): Long {
    var now by remember { mutableLongStateOf(model.now()) }
    LaunchedEffect(active) {
        now = model.now()
        while (active) {
            delay(50)
            now = model.now()
        }
    }
    // The stored value is stale in the first frame after a start.
    return if (active) maxOf(now, model.now()) else now
}

/** Rounded up, so 0:00 appears exactly at the end. */
internal fun remainingSeconds(dev: DevState, now: Long): Int {
    val total = dev.totalSeconds ?: return 0
    return ((total * 1000L - dev.elapsedMs(now) + 999) / 1000).toInt()
}

@Composable
internal fun ColumnScope.DevPane(model: MainViewModel, settings: AppSettings) {
    val dev by model.dev.collectAsStateWithLifecycle()
    Spacer(Modifier.height(12.dp))
    DevClock(model, dev, settings, Modifier.fillMaxWidth().weight(1f))
    Spacer(Modifier.height(12.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        PRESETS.forEach { seconds ->
            DarkroomButton(
                ClockTime.format(seconds), 22.dp, { model.setDevSeconds(seconds) },
                Modifier.weight(1f).height(56.dp),
                filled = settings.devSeconds == seconds, enabled = !dev.running,
            )
        }
        val custom = settings.devSeconds !in PRESETS
        DarkroomButton(
            if (custom) ClockTime.format(settings.devSeconds) else "SET", 22.dp,
            { model.open(Overlay.DEV_TIME) },
            Modifier.weight(1f).height(56.dp), filled = custom, enabled = !dev.running,
        )
    }
    Spacer(Modifier.height(12.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        DevButton(model, dev.running, Modifier.weight(3f))
        RepeatButton(model, settings.devRepeat, Modifier.weight(1f))
    }
    Spacer(Modifier.height(FOOTER_HEIGHT))
}

/** One turn is the whole time. Dark red filling, so the clock gives little light. */
@Composable
internal fun DevClock(model: MainViewModel, dev: DevState, settings: AppSettings, modifier: Modifier) {
    val now = tickingNow(model, dev.running)
    val total = dev.totalSeconds ?: settings.devSeconds
    val remaining = if (dev.running) remainingSeconds(dev, now) else total
    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        val side = min(maxWidth, maxHeight)
        val turn = dev.elapsedMs(now) / (total * 1000f)
        Canvas(
            Modifier.size(side).pointerInput(model) {
                detectTapGestures(onLongPress = { model.open(Overlay.DEV_TIME) })
            },
        ) {
            val ring = 3.dp.toPx()
            val inset = Offset(ring, ring)
            val inner = Size(size.width - 2 * ring, size.height - 2 * ring)
            drawArc(Darkroom.Dark, -90f, 360f * turn, useCenter = true, inset, inner)
            drawCircle(Darkroom.Dim, inner.width / 2, style = Stroke(ring))
            // The start and every full minute.
            for (second in 0 until total step 60) {
                // Long times: only every fifth minute gets a long mark, or the dial fills up.
                val mark = if (total <= 600 || second % 300 == 0) 22.dp else 10.dp
                rotate(360f * second / total) {
                    drawLine(
                        Darkroom.Red, Offset(center.x, ring), Offset(center.x, ring + mark.toPx()),
                        strokeWidth = 5.dp.toPx(),
                    )
                }
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Label(ClockTime.format(remaining), side * 0.30f)
            val sofar = ClockTime.format((dev.totalElapsedMs(now) / 1000).toInt())
            val stopped = dev.stoppedAfterMs
            val rounds = dev.running && (settings.devRepeat || dev.roundsDone > 0)
            val note = when {
                dev.finished -> "DONE"
                stopped != null -> "STOPPED AT ${ClockTime.format((stopped / 1000).toInt())}"
                rounds -> "ROUND ${dev.roundsDone + 1} · TOTAL $sofar"
                else -> "ELAPSED $sofar"
            }
            Label(note, side * if (rounds) 0.06f else 0.07f)
        }
    }
}

/** One tap plays, one tap stops. */
@Composable
internal fun DevButton(
    model: MainViewModel,
    running: Boolean,
    modifier: Modifier,
    height: Dp = BIG_BUTTON_HEIGHT,
) =
    IconButton(modifier.height(height), filled = false, model::pressDev, { contentDescription = if (running) "Stop" else "Play" }) {
        if (running) drawRect(it) else play(it)
    }

@Composable
internal fun RepeatButton(model: MainViewModel, on: Boolean, modifier: Modifier) =
    IconButton(
        modifier.height(BIG_BUTTON_HEIGHT), filled = on, model::toggleDevRepeat,
        {
            contentDescription = "Repeat"
            toggleableState = ToggleableState(on)
        },
    ) { repeatArrow(it) }

@Composable
private fun IconButton(
    modifier: Modifier,
    filled: Boolean,
    onClick: () -> Unit,
    describe: SemanticsPropertyReceiver.() -> Unit,
    icon: DrawScope.(Color) -> Unit,
) {
    Box(
        modifier
            .clip(Corner)
            .background(if (filled) Darkroom.Red else Darkroom.Black)
            .border(fit(3.dp, wide = 5.dp), Darkroom.Red, Corner)
            .clickable(null, null, role = Role.Button, onClick = onClick)
            .semantics(properties = describe),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(fit(54.dp, wide = 84.dp))) { icon(if (filled) Darkroom.Black else Darkroom.Red) }
    }
}

/** An open circle, clockwise, with an arrowhead at its end. */
private fun DrawScope.repeatArrow(color: Color) {
    val line = 6.dp.toPx()
    val head = 11.dp.toPx()
    val radius = size.width / 2 - head * 0.75f
    drawArc(
        color, -30f, 300f, useCenter = false,
        topLeft = Offset(center.x - radius, center.y - radius), size = Size(2 * radius, 2 * radius),
        style = Stroke(line),
    )
    rotate(-90f) {
        val end = Offset(center.x + radius, center.y)
        val arrow = Path().apply {
            moveTo(end.x - head, end.y)
            lineTo(end.x + head, end.y)
            lineTo(end.x, end.y + head * 1.4f)
            close()
        }
        drawPath(arrow, color)
    }
}

private fun DrawScope.play(color: Color) {
    val triangle = Path().apply {
        moveTo(size.width * 0.12f, 0f)
        lineTo(size.width, size.height / 2)
        lineTo(size.width * 0.12f, size.height)
        close()
    }
    drawPath(triangle, color)
}

/** The custom time, set the same way as in PRINT. */
@Composable
internal fun DevTimePanel(model: MainViewModel, settings: AppSettings, screen: ScreenState) {
    val time: @Composable (Modifier) -> Unit = { modifier ->
        BoxWithConstraints(
            modifier.fillMaxWidth().pointerInput(model) {
                detectTapGestures(onLongPress = { model.open(Overlay.DEV_KEYPAD) })
            },
            contentAlignment = Alignment.Center,
        ) {
            Label(ClockTime.format(settings.devSeconds), min(maxHeight * 0.8f, maxWidth / 2.7f))
        }
    }
    val controls: @Composable ColumnScope.() -> Unit = {
        DarkroomButton(
            "ENTER TIME", fit(21.dp, wide = 28.dp), { model.open(Overlay.DEV_KEYPAD) },
            Modifier.fillMaxWidth().height(fit(48.dp, wide = 72.dp)),
        )
        Spacer(Modifier.height(fit(10.dp, wide = 20.dp)))
        val stepSize = Modifier.size(fit(112.dp, wide = 190.dp), fit(112.dp, wide = 220.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            StepButton("−", { model.adjustDev(-1) }, stepSize, fastestRepeatMs = 80)
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Label("CHANGE", fit(14.dp, wide = 21.dp), color = Darkroom.Dim)
                Label("±${screen.devStep} s", fit(24.dp, wide = 32.dp))
            }
            StepButton("+", { model.adjustDev(1) }, stepSize, fastestRepeatMs = 80)
        }
        Spacer(Modifier.height(fit(8.dp, wide = 24.dp)))
        Label("STEP OF − AND +", fit(14.dp, wide = 20.dp), color = Darkroom.Dim)
        Spacer(Modifier.height(fit(4.dp, wide = 10.dp)))
        Choices(DEV_STEPS.map { it to "$it s" }, screen.devStep, onSelect = model::selectDevStep)
        Spacer(Modifier.height(12.dp))
    }
    if (LocalWide.current) {
        WidePanel("DEVELOPING TIME", model, screen, time, controls)
        return
    }
    Box(Modifier.fillMaxSize().background(Darkroom.Black).blockTouches()) {
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
            Label("DEVELOPING TIME", 24.dp, Modifier.padding(top = 16.dp))
            time(Modifier.weight(1f))
            controls()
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
internal fun DevKeypad(model: MainViewModel, settings: AppSettings) {
    val range = "${ClockTime.format(ClockTime.MIN_SECONDS)}–${ClockTime.format(ClockTime.MAX_SECONDS)}"
    DarkroomKeypad(
        title = "SET MIN:SEC",
        unit = "",
        hint = "PREV ${ClockTime.format(settings.devSeconds)} · $range",
        maxLength = 4,
        maxPoints = 0,
        format = ClockTime::typed,
        isValid = { ClockTime.parse(it) != null },
        onConfirm = { text ->
            ClockTime.parse(text)?.let(model::setDevSeconds)
            model.close()
        },
        onDismiss = model::close,
    )
}
