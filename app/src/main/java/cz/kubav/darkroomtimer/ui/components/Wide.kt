package cz.kubav.darkroomtimer.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import cz.kubav.darkroomtimer.ui.theme.Darkroom

/** START, STOP, TURN ON, USE, SET and DONE: always the same place at the bottom left. */
val WIDE_BUTTON_HEIGHT = 200.dp

/** Tablet in landscape. Left the time and the next step, right everything that is set. */
@Composable
fun WidePanes(
    modifier: Modifier,
    left: @Composable ColumnScope.() -> Unit,
    right: @Composable ColumnScope.() -> Unit,
) {
    Row(modifier) {
        Column(Modifier.weight(680f).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally, content = left)
        Spacer(Modifier.width(19.dp))
        Box(Modifier.width(2.dp).fillMaxHeight().background(Darkroom.Dark))
        Spacer(Modifier.width(19.dp))
        Column(Modifier.weight(520f).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally, content = right)
    }
}

/** As large as the main button allows, long texts smaller. */
fun wideTextSize(text: String): Dp = min(94.dp, 1040.dp / text.length)

@Composable
fun WideAction(text: String, onClick: () -> Unit, enabled: Boolean = true) =
    ActionButton(
        text, wideTextSize(text), onClick,
        Modifier.fillMaxWidth().height(WIDE_BUTTON_HEIGHT), enabled = enabled,
        outlineWidth = 5.dp,
    )
