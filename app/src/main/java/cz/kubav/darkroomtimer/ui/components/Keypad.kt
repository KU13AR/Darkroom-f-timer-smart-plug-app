package cz.kubav.darkroomtimer.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import cz.kubav.darkroomtimer.ui.theme.Darkroom

/**
 * The only way to type anything. [hint] shows the previous value and the allowed range; with
 * [range] both get a larger line of their own.
 * [more] is a button at the top left that opens another screen, its name has two lines; [hintLines] shows a longer hint smaller.
 * SET stays disabled until [isValid]; it repeats the value it is about to store.
 */
@Composable
fun DarkroomKeypad(
    title: String,
    unit: String,
    hint: String,
    maxLength: Int,
    isValid: (String) -> Boolean,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
    initial: String = "",
    signed: Boolean = false,
    range: String? = null,
    maxPoints: Int = 1,
    more: Pair<String, () -> Unit>? = null,
    hintLines: Int = 1,
    format: (String) -> String = { it.replace('-', '−') },
) {
    var text by remember { mutableStateOf(initial) }
    val valid = isValid(text)
    val suffix = if (unit.isEmpty()) "" else " $unit"
    val shown = format(text)

    fun press(key: String) {
        text = when (key) {
            "DEL" -> text.dropLast(1)
            "±" -> if (text.startsWith("-")) text.drop(1) else "-$text"
            "." -> if (text.count { it == '.' } < maxPoints) (text + key).take(maxLength) else text
            else -> (text + key).take(maxLength)
        }
    }

    val corner = if (signed) "±" else if (maxPoints == 0) "00" else "."
    val rows = listOf("123", "456", "789").map { row -> row.map { it.toString() } }
        .plusElement(listOf(corner, "0", "DEL"))
    val display: @Composable ColumnScope.() -> Unit = {
        val moreWidth = fit(132.dp, wide = 190.dp)
        BoxWithConstraints(Modifier.fillMaxWidth().height(if (more != null) fit(56.dp, wide = 80.dp) else 56.dp), contentAlignment = Alignment.Center) {
            // Centred in the row, or between the buttons when it would touch one.
            val size = fit(20.dp, wide = 26.dp)
            val width = size * 0.64f * title.length
            val left = if (more != null) moreWidth + 8.dp else 0.dp
            val centred = more == null && width <= maxWidth - 176.dp
            val room = maxWidth - left - 88.dp
            Box(
                if (centred) Modifier else Modifier.fillMaxWidth().padding(start = left, end = 88.dp),
                contentAlignment = Alignment.Center,
            ) {
                Label(title, if (centred) size else min(size, room / (0.64f * title.length)), color = Darkroom.Dim)
            }
            more?.let { (name, open) ->
                DarkroomButton(
                    name, fit(18.dp, wide = 26.dp), open,
                    Modifier.align(Alignment.CenterStart).width(moreWidth).fillMaxHeight(), maxLines = 2, opens = true,
                )
            }
            DarkroomButton(
                "CLR", 16.dp, { text = "" },
                Modifier.align(Alignment.CenterEnd).width(80.dp).height(48.dp),
            )
        }
        BoxWithConstraints(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
            val chars = maxOf(shown.length, 4)
            val long = unit == "cm" || unit == "in"
            val size = min(maxHeight * 0.75f, maxWidth / (0.58f * chars + if (long) 0.6f else 0.35f))
            Row {
                Label(shown.ifEmpty { "–" }, size, Modifier.alignByBaseline())
                if (unit == "s" || long) {
                    Label(unit, size * 0.4f, Modifier.alignByBaseline().padding(start = 6.dp))
                }
            }
        }
        Box(Modifier.fillMaxWidth().height(2.dp).background(Darkroom.Red))
        val warn = text.isNotEmpty() && !valid
        val rangeColor = if (warn) Darkroom.Red else Darkroom.Dim
        if (range == null) {
            Label(hint, fit(16.dp, wide = 24.dp), Modifier.fillMaxWidth(), rangeColor, TextAlign.Center)
        } else {
            Column {
                val hintSize = if (hintLines > 1) fit(21.dp, 18.dp, 32.dp) else fit(32.dp, 24.dp, 46.dp)
                Label(hint, hintSize, Modifier.fillMaxWidth(), align = TextAlign.Center, maxLines = hintLines)
                Label(range, fit(24.dp, 18.dp, 34.dp), Modifier.fillMaxWidth(), rangeColor, TextAlign.Center)
            }
        }
    }

    val base = Modifier.fillMaxSize().background(Darkroom.Black).blockTouches()
    if (LocalWide.current) {
        WidePanes(
            base,
            left = {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp), content = display)
                Spacer(Modifier.height(16.dp))
                val set = if (valid) "SET $shown$suffix" else "SET"
                WideAction(set, { onConfirm(text) }, enabled = valid)
            },
            right = {
                rows.forEach { row ->
                    Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        row.forEach { key ->
                            DarkroomButton(
                                key, if (key == "DEL") 36.dp else 60.dp, { press(key) },
                                Modifier.weight(1f).fillMaxHeight(),
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                }
                DarkroomButton("CANCEL", 36.dp, onDismiss, Modifier.fillMaxWidth().height(110.dp))
            },
        )
        return
    }
    Column(base, verticalArrangement = Arrangement.spacedBy(fit(10.dp, 8.dp))) {
        display()
        rows.forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { key ->
                    DarkroomButton(
                        key, if (key == "DEL") 24.dp else 34.dp, { press(key) },
                        Modifier.weight(1f).height(fit(72.dp, 60.dp)),
                    )
                }
            }
        }
        Row(
            Modifier.padding(top = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            DarkroomButton("CANCEL", 18.dp, onDismiss, Modifier.weight(1f).height(fit(96.dp, 80.dp)))
            ActionButton(
                if (valid) "SET $shown$suffix" else "SET",
                if (maxLength > 8) 19.dp else 28.dp,
                { onConfirm(text) },
                Modifier.weight(2f).height(fit(96.dp, 80.dp)), enabled = valid,
            )
        }
    }
}
