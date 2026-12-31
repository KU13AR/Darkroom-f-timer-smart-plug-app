package cz.kubav.darkroomtimer.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import cz.kubav.darkroomtimer.ui.theme.Darkroom

/** Swallows touches so nothing behind an overlay reacts. */
fun Modifier.blockTouches(onTap: () -> Unit = {}): Modifier =
    clickable(interactionSource = null, indication = null, onClick = onTap)

/** Inline message, optionally with one action. */
@Composable
fun DarkroomBanner(
    text: String,
    modifier: Modifier = Modifier,
    action: String? = null,
    onAction: () -> Unit = {},
) {
    Column(
        modifier
            .fillMaxWidth()
            .clip(Corner)
            .background(Darkroom.Black)
            .border(2.dp, Darkroom.Red, Corner)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Label(text, 22.dp, Modifier.fillMaxWidth(), align = TextAlign.Center, maxLines = 3)
        if (action != null) {
            ActionButton(
                action, 22.dp, onAction,
                Modifier.fillMaxWidth().height(72.dp),
            )
        }
    }
}

/** Full-screen dialog drawn in the main window, never a system one. */
@Composable
fun DarkroomDialog(
    title: String,
    onDismiss: () -> Unit,
    dismissText: String = "CANCEL",
    content: @Composable () -> Unit,
) {
    Box(
        Modifier.fillMaxSize().background(Darkroom.Black).blockTouches(),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier.widthIn(max = 640.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Label(title, 24.dp, Modifier.fillMaxWidth(), align = TextAlign.Center, maxLines = 2)
            content()
            DarkroomButton(dismissText, 20.dp, onDismiss, Modifier.fillMaxWidth().height(64.dp))
        }
    }
}

@Composable
fun <T> DarkroomPicker(
    title: String,
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit,
) {
    DarkroomDialog(title, onDismiss) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            options.chunked(2).forEach { pair ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    pair.forEach { (value, text) ->
                        DarkroomButton(
                            text, 24.dp, { onSelect(value) },
                            Modifier.weight(1f).height(72.dp), filled = value == selected,
                        )
                    }
                }
            }
        }
    }
}

