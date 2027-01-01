package cz.kubav.darkroomtimer.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import cz.kubav.darkroomtimer.core.ExposureTiming
import cz.kubav.darkroomtimer.core.LengthUnit
import cz.kubav.darkroomtimer.core.Negative
import cz.kubav.darkroomtimer.core.NewSize
import cz.kubav.darkroomtimer.core.PrintSize
import cz.kubav.darkroomtimer.settings.AppSettings
import cz.kubav.darkroomtimer.ui.components.ActionButton
import cz.kubav.darkroomtimer.ui.components.DarkroomButton
import cz.kubav.darkroomtimer.ui.components.DarkroomKeypad
import cz.kubav.darkroomtimer.ui.components.Label
import cz.kubav.darkroomtimer.ui.components.LocalWide
import cz.kubav.darkroomtimer.ui.components.WideAction
import cz.kubav.darkroomtimer.ui.components.WidePanes
import cz.kubav.darkroomtimer.ui.components.blockTouches
import cz.kubav.darkroomtimer.ui.components.fit
import cz.kubav.darkroomtimer.ui.theme.Darkroom

private const val ESTIMATE = "ESTIMATE · MAKE A TEST STRIP"

/** Estimates the time of a print of another size. Only fills in BASE, never touches the lamp. */
@Composable
internal fun NewSizeScreen(model: MainViewModel, settings: AppSettings, screen: ScreenState) {
    val size = screen.newSize
    val problem = size.problem(settings.linear)
    val use = problem ?: "USE ${ExposureTiming.formatSeconds(size.seconds)} s\nAS BASE"
    val sheet = Modifier.fillMaxSize().background(Darkroom.Black).blockTouches()
    if (LocalWide.current) {
        WidePanes(
            sheet,
            left = {
                Label("NEW PRINT SIZE", 34.dp, Modifier.padding(top = 8.dp))
                BigTime(size.seconds, Modifier.fillMaxWidth().weight(1f))
                Label(size.stopsLabel, 46.dp)
                Label(ESTIMATE, 24.dp, Modifier.padding(top = 6.dp, bottom = 24.dp), Darkroom.Dim)
                WideAction(use.replace('\n', ' '), model::useNewSize, enabled = problem == null)
            },
            right = {
                OldTimeButton(model, size, Modifier.fillMaxWidth().height(76.dp))
                Spacer(Modifier.height(24.dp))
                Entries(model, size)
                Spacer(Modifier.weight(1f))
                DarkroomButton("CANCEL", 36.dp, model::close, Modifier.fillMaxWidth().height(110.dp))
            },
        )
        return
    }
    Column(sheet, horizontalAlignment = Alignment.CenterHorizontally) {
        Row(Modifier.fillMaxWidth().height(56.dp), verticalAlignment = Alignment.CenterVertically) {
            Label("NEW PRINT\nSIZE", 20.dp, Modifier.weight(1f), maxLines = 2)
            OldTimeButton(model, size, Modifier.width(212.dp).height(48.dp))
        }
        Spacer(Modifier.height(fit(10.dp, 4.dp)))
        Entries(model, size)
        BigTime(size.seconds, Modifier.fillMaxWidth().weight(1f))
        Label(size.stopsLabel, fit(26.dp, 22.dp))
        Label(ESTIMATE, 14.dp, Modifier.padding(top = 4.dp, bottom = fit(16.dp, 8.dp)), Darkroom.Dim)
        // In the places of CANCEL and SET of the keypad.
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            DarkroomButton("CANCEL", 18.dp, model::close, Modifier.weight(1f).height(fit(96.dp, 80.dp)))
            ActionButton(
                use, 26.dp, model::useNewSize, Modifier.weight(2f).height(fit(96.dp, 80.dp)),
                enabled = problem == null, maxLines = 2,
            )
        }
    }
}

@Composable
private fun OldTimeButton(model: MainViewModel, size: NewSize, modifier: Modifier) = DarkroomButton(
    "OLD TIME ${ExposureTiming.formatSeconds(size.oldSeconds)} s", fit(20.dp, wide = 32.dp),
    { model.open(Overlay.OLD_TIME) }, modifier, opens = true,
)

/** Everything the estimate depends on, apart from the old time. */
@Composable
private fun Entries(model: MainViewModel, size: NewSize) {
    Column {
        Label("NEGATIVE", fit(14.dp, wide = 20.dp), color = Darkroom.Dim)
        Spacer(Modifier.height(fit(6.dp, 4.dp, 10.dp)))
        Choices(Negative.entries.map { it to it.label }, size.negative, fit(15.dp, 14.dp, 24.dp), onSelect = model::selectNegative)
        Spacer(Modifier.height(fit(14.dp, 8.dp, 26.dp)))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            for (ofOld in listOf(true, false)) {
                Column(Modifier.weight(1f)) {
                    Label(if (ofOld) "OLD PRINT" else "NEW PRINT", fit(18.dp, wide = 26.dp))
                    Spacer(Modifier.height(fit(6.dp, 4.dp, 12.dp)))
                    val paper = size.size(ofOld).label
                    // CROP with a decimal is long.
                    val small = paper.length > 10
                    DarkroomButton(
                        paper, if (small) fit(16.dp, wide = 23.dp) else fit(20.dp, wide = 30.dp),
                        { model.openPapers(ofOld) },
                        Modifier.fillMaxWidth().height(fit(64.dp, 52.dp, 106.dp)), opens = true,
                    )
                    Spacer(Modifier.height(fit(8.dp, 6.dp, 14.dp)))
                    val index = if (ofOld) size.oldAperture else size.newAperture
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        val step = Modifier.width(fit(50.dp, wide = 76.dp)).height(fit(52.dp, 44.dp, 84.dp))
                        DarkroomButton("−", fit(30.dp, wide = 46.dp), { model.stepAperture(ofOld, -1) }, step, enabled = index > 0)
                        Label(
                            "f/${NewSize.APERTURES[index]}", fit(19.dp, wide = 30.dp), Modifier.weight(1f),
                            align = TextAlign.Center,
                        )
                        DarkroomButton(
                            "+", fit(30.dp, wide = 46.dp), { model.stepAperture(ofOld, 1) }, step,
                            enabled = index < NewSize.APERTURES.lastIndex,
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun PaperScreen(model: MainViewModel, settings: AppSettings, screen: ScreenState) {
    val title = if (screen.paperOfOld) "OLD PAPER" else "NEW PAPER"
    val chosen = screen.newSize.size(screen.paperOfOld)
    val sheet = Modifier.fillMaxSize().background(Darkroom.Black).blockTouches()
    if (LocalWide.current) {
        WidePanes(
            sheet,
            left = {
                Label(title, 34.dp, Modifier.padding(top = 8.dp))
                BigTime(screen.newSize.seconds, Modifier.fillMaxWidth().weight(1f))
                Label(chosen.label, 46.dp)
                Label(screen.newSize.stopsLabel, 30.dp, Modifier.padding(top = 6.dp, bottom = 24.dp), Darkroom.Dim)
                WideAction("DONE", model::donePaper)
            },
            right = { Papers(model, settings, chosen) },
        )
        return
    }
    Column(sheet) {
        Box(Modifier.height(fit(44.dp, 34.dp)), contentAlignment = Alignment.CenterStart) { Label(title, 20.dp) }
        Papers(model, settings, chosen)
        Spacer(Modifier.weight(1f))
        ActionButton("DONE", 34.dp, model::donePaper, Modifier.fillMaxWidth().height(fit(96.dp, 80.dp)))
    }
}

@Composable
private fun Papers(model: MainViewModel, settings: AppSettings, chosen: PrintSize) {
    val unit = settings.newSize.unit
    val gap = Arrangement.spacedBy(10.dp)
    val height = Modifier.height(fit(64.dp, 52.dp, 84.dp))
    val textSize = fit(24.dp, wide = 34.dp)
    Column(verticalArrangement = gap) {
        Choices(LengthUnit.entries.map { it to it.label }, unit, fit(20.dp, wide = 30.dp), onSelect = model::selectUnit)
        unit.papers.chunked(2).forEach { pair ->
            Row(horizontalArrangement = gap) {
                pair.forEach { paper ->
                    DarkroomButton(
                        paper.sides, textSize, { model.selectPaper(paper) },
                        height.weight(1f), filled = paper == chosen,
                    )
                }
            }
        }
        Spacer(Modifier.height(fit(6.dp, 0.dp, 6.dp)))
        val own = settings.newSize.own(unit)
        val crop = (chosen as? PrintSize.Crop)?.takeIf { it.unit == unit }
        Row(horizontalArrangement = gap) {
            DarkroomButton(
                own?.sides ?: "SET", textSize, model::ownPaper, height.weight(1f),
                filled = own != null && own == chosen && own !in unit.papers,
            )
            val cropText = crop?.label ?: "CROP"
            DarkroomButton(
                cropText, if (cropText.length > 10) fit(18.dp, wide = 26.dp) else textSize,
                { model.open(Overlay.CROP_SIDE) }, height.weight(1f), filled = crop != null,
            )
        }
        Row(horizontalArrangement = gap) {
            for (note in listOf("OTHER\nPAPER SIZE", "PART OF THE\nNEGATIVE")) {
                Label(note, fit(14.dp, wide = 22.dp), Modifier.weight(1f), Darkroom.Dim, TextAlign.Center, maxLines = 2)
            }
        }
    }
}

@Composable
internal fun OldTimeKeypad(model: MainViewModel, screen: ScreenState) {
    val low = ExposureTiming.MIN_BASE_SECONDS
    val high = ExposureTiming.MAX_TARGET_SECONDS
    DarkroomKeypad(
        title = "OLD TIME",
        unit = "s",
        hint = "PREV ${ExposureTiming.formatSeconds(screen.newSize.oldSeconds)} s",
        range = "RANGE $low–${high.toInt()} s",
        maxLength = 6,
        isValid = { text ->
            val value = text.toDoubleOrNull()
            value != null && value in low..high && text.substringAfter('.', "").length <= 2
        },
        onConfirm = { model.setOldTime(it.toDouble()) },
        onDismiss = model::close,
    )
}

@Composable
internal fun PaperWidthKeypad(model: MainViewModel, settings: AppSettings) {
    val unit = settings.newSize.unit
    val own = settings.newSize.own(unit)
    LengthKeypad(
        "PAPER WIDTH", unit, if (own != null) "PREV ${own.sides} ${unit.small}" else "OTHER PAPER SIZE",
        model::setPaperWidth, model::close,
    )
}

@Composable
internal fun PaperHeightKeypad(model: MainViewModel, settings: AppSettings, screen: ScreenState) {
    val unit = settings.newSize.unit
    LengthKeypad(
        "PAPER HEIGHT", unit, "WIDTH ${unit.format(screen.paperWidth)} ${unit.small}",
        model::setPaperHeight, model::close,
    )
}

@Composable
internal fun CropKeypad(model: MainViewModel, settings: AppSettings) = LengthKeypad(
    "WHOLE IMAGE · LONG SIDE", settings.newSize.unit, "MEASURE IT ON THE EASEL,\nALSO OUTSIDE THE PAPER",
    model::setCrop, model::close, hintLines = 2,
)

@Composable
private fun LengthKeypad(
    title: String,
    unit: LengthUnit,
    hint: String,
    onConfirm: (Double) -> Unit,
    onDismiss: () -> Unit,
    hintLines: Int = 1,
) = DarkroomKeypad(
    title = title,
    unit = unit.small,
    hint = hint,
    hintLines = hintLines,
    range = "RANGE ${unit.min.toInt()}–${unit.max.toInt()} ${unit.small}",
    maxLength = 5,
    isValid = { text ->
        val value = text.toDoubleOrNull()
        value != null && unit.accepts(value) && text.substringAfter('.', "").length <= 1
    },
    onConfirm = { onConfirm(it.toDouble()) },
    onDismiss = onDismiss,
)
