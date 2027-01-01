package cz.kubav.darkroomtimer.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import cz.kubav.darkroomtimer.ui.theme.Darkroom

/** Sizes are in dp on purpose: the layout must not break with the phone's font scale. */
@Composable
fun Label(
    text: String,
    size: Dp,
    modifier: Modifier = Modifier,
    color: Color = Darkroom.Red,
    align: TextAlign = TextAlign.Start,
    maxLines: Int = 1,
) {
    val fontSize = with(LocalDensity.current) { size.toSp() }
    BasicText(
        text = text,
        modifier = modifier,
        style = Darkroom.Text.copy(color = color, fontSize = fontSize, textAlign = align),
        maxLines = maxLines,
        softWrap = maxLines > 1,
        overflow = TextOverflow.Clip,
    )
}

/** The one corner shape of the app. */
val Corner = RoundedCornerShape(10.dp)

/** Flat button: filled red with black text, or outlined. Pressed state is flat dark red. */
@Composable
fun DarkroomButton(
    text: String,
    textSize: Dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    filled: Boolean = false,
    enabled: Boolean = true,
    outline: Color = Darkroom.Dim,
    outlineWidth: Dp = 1.5.dp,
    textColor: Color = Darkroom.Red,
    maxLines: Int = 1,
    opens: Boolean = false,
) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val fill = when {
        pressed -> Darkroom.Dark
        filled && enabled -> Darkroom.Red
        else -> Darkroom.Black
    }
    val content = when {
        !enabled -> Darkroom.Off
        filled -> Darkroom.Black
        else -> textColor
    }
    Box(
        modifier = modifier
            .clip(Corner)
            .background(fill)
            .border(outlineWidth, if (enabled) outline else Darkroom.Off, Corner)
            .clickable(
                interactionSource = source,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Label(
            text, textSize, if (opens) Modifier.padding(end = 18.dp) else Modifier,
            color = content, align = TextAlign.Center, maxLines = maxLines,
        )
        if (opens) Triangle(content, Modifier.align(Alignment.CenterEnd).padding(end = 8.dp))
    }
}

/** Marks a button that opens another screen. */
@Composable
fun Triangle(color: Color, modifier: Modifier) {
    Canvas(modifier.size(13.dp, 9.dp)) {
        val down = Path().apply {
            moveTo(0f, 0f)
            lineTo(size.width, 0f)
            lineTo(size.width / 2, size.height)
            close()
        }
        drawPath(down, color)
    }
}

/** The large action of a screen: outlined, so it gives little light. */
@Composable
fun ActionButton(
    text: String,
    textSize: Dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    outlineWidth: Dp = 3.dp,
    maxLines: Int = 1,
) = DarkroomButton(
    text, textSize, onClick, modifier,
    enabled = enabled, outline = Darkroom.Red, outlineWidth = outlineWidth, maxLines = maxLines,
)

/** True below [SHORT_SCREEN], as on older 16:9 phones: controls shrink so that the time stays readable. */
val LocalShortScreen = staticCompositionLocalOf { false }

val SHORT_SCREEN = 700.dp

/** True on a tablet in landscape: time and main button on the left, controls on the right. */
val LocalWide = staticCompositionLocalOf { false }

/** [normal], or [short] on a short screen, or [wide] on a tablet in landscape. */
@Composable
fun fit(normal: Dp, short: Dp = normal, wide: Dp = normal): Dp = when {
    LocalWide.current -> wide
    LocalShortScreen.current -> short
    else -> normal
}

/**
 * − or +. Steps on touch-down and, when held, keeps stepping and speeds up from [firstRepeatMs]
 * to [fastestRepeatMs]. [note] is the time one step leads to. [onStep] returns false at a limit, which ends the repeating.
 */
@Composable
fun StepButton(
    text: String,
    onStep: () -> Boolean,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    firstRepeatMs: Long = 160,
    fastestRepeatMs: Long = 40,
    note: String? = null,
) {
    var pressed by remember { mutableStateOf(false) }
    val step by rememberUpdatedState(onStep)
    val active by rememberUpdatedState(enabled)
    val first by rememberUpdatedState(firstRepeatMs)
    val fastest by rememberUpdatedState(fastestRepeatMs)
    Box(
        modifier = modifier
            .clip(Corner)
            .background(if (pressed) Darkroom.Dark else Darkroom.Black)
            .border(2.dp, if (enabled) Darkroom.Red else Darkroom.Off, Corner)
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown()
                    if (!active) return@awaitEachGesture
                    pressed = true
                    try {
                        var repeating = step()
                        var wait = HOLD_DELAY_MS
                        var interval = first.toDouble()
                        while (true) {
                            val released = withTimeoutOrNull(wait) {
                                waitForUpOrCancellation()
                                true
                            }
                            if (released == true) break
                            repeating = repeating && active && step()
                            wait = interval.toLong()
                            interval = (interval * SPEED_UP).coerceAtLeast(fastest.toDouble())
                        }
                    } finally {
                        pressed = false
                    }
                }
            }
            .semantics {
                role = Role.Button
                onClick { active && step() }
            },
        contentAlignment = Alignment.Center,
    ) {
        val color = if (enabled) Darkroom.Red else Darkroom.Off
        if (note == null) {
            Label(text, fit(72.dp, wide = 100.dp), color = color)
        } else {
            Label(text, fit(64.dp, wide = 100.dp), Modifier.align(Alignment.TopCenter), color)
            Label(
                note, fit(22.dp, wide = 32.dp),
                Modifier.align(Alignment.BottomCenter).padding(bottom = fit(8.dp, wide = 20.dp)), color,
            )
        }
    }
}

private const val HOLD_DELAY_MS = 400L
private const val SPEED_UP = 0.94
