package cz.kubav.darkroomtimer.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.unit.dp
import cz.kubav.darkroomtimer.ui.theme.Darkroom
import kotlin.math.roundToInt

private val THUMB_RADIUS = 24.dp

/** Whole steps with a tick for each. Tap anywhere or drag sideways; scrolling over it changes nothing. */
@Composable
fun StepSlider(
    description: String,
    range: IntRange,
    value: Int,
    onChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val change by rememberUpdatedState(onChange)
    val steps = range.last - range.first
    Canvas(
        modifier
            .fillMaxWidth()
            .height(72.dp)
            .pointerInput(range) {
                detectTapGestures { change(valueAt(it.x, range)) }
            }
            .pointerInput(range) {
                detectHorizontalDragGestures { pointer, _ ->
                    pointer.consume()
                    change(valueAt(pointer.position.x, range))
                }
            }
            .semantics {
                contentDescription = description
                progressBarRangeInfo = ProgressBarRangeInfo(
                    value.toFloat(), range.first.toFloat()..range.last.toFloat(), steps - 1,
                )
                setProgress { change(it.roundToInt().coerceIn(range)); true }
            },
    ) {
        val inset = THUMB_RADIUS.toPx()
        fun x(step: Int) = inset + (size.width - 2 * inset) * step / steps
        drawLine(
            Darkroom.Dim, Offset(inset, center.y), Offset(size.width - inset, center.y), 4.dp.toPx(),
        )
        for (step in 0..steps) {
            drawLine(
                Darkroom.Dim, Offset(x(step), center.y - 14.dp.toPx()),
                Offset(x(step), center.y + 14.dp.toPx()), 3.dp.toPx(),
            )
        }
        drawCircle(Darkroom.Red, inset, Offset(x(value - range.first), center.y))
    }
}

private fun PointerInputScope.valueAt(x: Float, range: IntRange): Int {
    val inset = THUMB_RADIUS.toPx()
    val place = (x - inset) / (size.width - 2 * inset) * (range.last - range.first)
    return (range.first + place.roundToInt()).coerceIn(range)
}
