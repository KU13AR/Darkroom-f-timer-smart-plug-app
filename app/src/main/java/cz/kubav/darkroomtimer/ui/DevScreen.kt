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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cz.kubav.darkroomtimer.core.ClockTime
import cz.kubav.darkroomtimer.engine.DevState
import cz.kubav.darkroomtimer.settings.AppSettings
import cz.kubav.darkroomtimer.ui.components.Corner
import cz.kubav.darkroomtimer.ui.components.DarkroomBanner
import cz.kubav.darkroomtimer.ui.components.DarkroomButton
import cz.kubav.darkroomtimer.ui.components.DarkroomKeypad
import cz.kubav.darkroomtimer.ui.components.Label
import cz.kubav.darkroomtimer.ui.components.StepButton
import cz.kubav.darkroomtimer.ui.components.blockTouches
import cz.kubav.darkroomtimer.ui.theme.Darkroom
import kotlinx.coroutines.delay

private val PRESETS = listOf(60, 90, 120)
private val DEV_STEPS = listOf(5, 10, 30)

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
    DevClock(model, dev, settings.devSeconds, Modifier.fillMaxWidth().weight(1f))
    Spacer(Modifier.height(12.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        val free = dev.idle || dev.finished
        PRESETS.forEach { seconds ->
            DarkroomButton(
                ClockTime.format(seconds), 22.dp, { model.setDevSeconds(seconds) },
                Modifier.weight(1f).height(56.dp),
                filled = settings.devSeconds == seconds, enabled = free,
            )
        }
        val custom = settings.devSeconds !in PRESETS
        DarkroomButton(
            if (custom) ClockTime.format(settings.devSeconds) else "SET", 22.dp,
            {
                model.setDevSeconds(settings.devSeconds)
                model.open(Overlay.DEV_TIME)
            },
            Modifier.weight(1f).height(56.dp), filled = custom, enabled = free,
        )
    }
    Spacer(Modifier.height(12.dp))
    Row(
        Modifier.fillMaxWidth().height(BIG_BUTTON_HEIGHT),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        PictoButton(
            if (dev.running) "Pause" else "Play", Modifier.weight(2f),
            filled = true, onClick = model::toggleDev,
        ) { if (dev.running) pause(it) else play(it) }
        PictoButton(
            "Stop", Modifier.weight(1f), enabled = !dev.idle, onClick = model::stopDev,
        ) { stop(it) }
    }
    Spacer(Modifier.height(FOOTER_HEIGHT))
}

/** One turn is 60 s. Dark red filling, so the clock gives little light and the digits stand out. */
@Composable
private fun DevClock(model: MainViewModel, dev: DevState, setSeconds: Int, modifier: Modifier) {
    val now = tickingNow(model, dev.running)
    val total = dev.totalSeconds ?: setSeconds
    val elapsedMs = dev.elapsedMs(now)
    val remaining = if (dev.idle) total else remainingSeconds(dev, now)
    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        val side = min(maxWidth, maxHeight)
        val turn = when {
            dev.finished && total % 60 == 0 -> 1f
            else -> (elapsedMs % 60_000) / 60_000f
        }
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
            val mark = 26.dp.toPx()
            for (y in listOf(ring, size.height - ring - mark)) {
                drawLine(
                    Darkroom.Red, Offset(center.x, y), Offset(center.x, y + mark),
                    strokeWidth = 5.dp.toPx(),
                )
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Label(ClockTime.format(remaining), side * 0.30f)
            Label(
                if (dev.finished) "DONE" else "ELAPSED ${ClockTime.format(total - remaining)}",
                side * 0.07f,
            )
        }
    }
}

@Composable
private fun PictoButton(
    name: String,
    modifier: Modifier,
    filled: Boolean = false,
    enabled: Boolean = true,
    onClick: () -> Unit,
    picture: DrawScope.(Color) -> Unit,
) {
    val color = when {
        !enabled -> Darkroom.Dark
        filled -> Darkroom.Black
        else -> Darkroom.Red
    }
    Box(
        modifier
            .fillMaxSize()
            .clip(Corner)
            .background(if (filled) Darkroom.Red else Darkroom.Black)
            .border(3.dp, if (enabled) Darkroom.Red else Darkroom.Dark, Corner)
            .clickable(null, null, enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = name },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(60.dp)) { picture(color) }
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

private fun DrawScope.pause(color: Color) {
    val bar = Size(size.width * 0.32f, size.height)
    drawRect(color, Offset.Zero, bar)
    drawRect(color, Offset(size.width - bar.width, 0f), bar)
}

private fun DrawScope.stop(color: Color) = drawRect(color)

/** The custom time, set the same way as in PRINT. */
@Composable
internal fun DevTimePanel(model: MainViewModel, settings: AppSettings, screen: ScreenState) {
    Box(Modifier.fillMaxSize().background(Darkroom.Black).blockTouches()) {
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
            Label("DEVELOPING TIME", 24.dp, Modifier.padding(top = 16.dp))
            BoxWithConstraints(
                Modifier.fillMaxWidth().weight(1f).pointerInput(model) {
                    detectTapGestures(onLongPress = { model.open(Overlay.DEV_KEYPAD) })
                },
                contentAlignment = Alignment.Center,
            ) {
                Label(ClockTime.format(settings.devSeconds), min(maxHeight * 0.8f, maxWidth / 2.7f))
            }
            DarkroomButton(
                "ENTER TIME", 21.dp, { model.open(Overlay.DEV_KEYPAD) },
                Modifier.fillMaxWidth().height(48.dp),
            )
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                StepButton("−", { model.adjustDev(-1) }, Modifier.size(112.dp), fastestRepeatMs = 80)
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Label("CHANGE", 14.dp, color = Darkroom.Dim)
                    Label("±${screen.devStep} s", 24.dp)
                }
                StepButton("+", { model.adjustDev(1) }, Modifier.size(112.dp), fastestRepeatMs = 80)
            }
            Spacer(Modifier.height(8.dp))
            Label("STEP OF − AND +", 14.dp, color = Darkroom.Dim)
            Spacer(Modifier.height(4.dp))
            Choices(DEV_STEPS.map { it to "$it s" }, screen.devStep, model::selectDevStep)
            Spacer(Modifier.height(12.dp))
            DarkroomButton(
                "DONE", 42.dp, model::close,
                Modifier.fillMaxWidth().height(BIG_BUTTON_HEIGHT), filled = true,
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
