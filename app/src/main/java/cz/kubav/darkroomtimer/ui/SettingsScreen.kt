package cz.kubav.darkroomtimer.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cz.kubav.darkroomtimer.core.ExposureTiming
import cz.kubav.darkroomtimer.core.PrivateIpv4
import cz.kubav.darkroomtimer.engine.EnlargerState
import cz.kubav.darkroomtimer.settings.AppSettings
import cz.kubav.darkroomtimer.ui.components.DarkroomButton
import cz.kubav.darkroomtimer.ui.components.DarkroomDialog
import cz.kubav.darkroomtimer.ui.components.DarkroomKeypad
import cz.kubav.darkroomtimer.ui.components.DarkroomPicker
import cz.kubav.darkroomtimer.ui.components.Label
import cz.kubav.darkroomtimer.ui.components.blockTouches
import cz.kubav.darkroomtimer.ui.theme.Darkroom
import kotlin.math.abs
import kotlin.math.roundToInt

private enum class Editor { NONE, IP, FOCUS_TIMEOUT, RELAY_OFFSET }

private val BRIGHTNESS_LEVELS = listOf(1, 2, 3, 5, 7, 10, 15, 20, 30, 40, 50, 60, 70, 80, 90, 100)
private val FOCUS_TIMEOUTS = listOf(60, 120, 180, 300, 420, 600)

@Composable
fun SettingsScreen(model: MainViewModel, settings: AppSettings, plug: EnlargerState) {
    val search by model.search.collectAsStateWithLifecycle()
    var editor by remember { mutableStateOf(Editor.NONE) }
    val closeEditor = { editor = Editor.NONE }
    BackHandler(enabled = editor != Editor.NONE, onBack = closeEditor)
    BackHandler(enabled = search != null, onBack = model::closeSearch)

    Box(Modifier.fillMaxSize().background(Darkroom.Black).blockTouches()) {
        Column(Modifier.fillMaxSize()) {
            Row(Modifier.fillMaxWidth().height(64.dp), verticalAlignment = Alignment.CenterVertically) {
                Label("SETTINGS", 24.dp, Modifier.weight(1f))
                DarkroomButton("CLOSE", 18.dp, model::close, Modifier.width(120.dp).height(56.dp))
            }
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                Section("PLUG · ${plug.leftStatus}")
                Spacer(Modifier.height(10.dp))
                DarkroomButton(
                    "FIND PLUG", 24.dp, model::findPlug,
                    Modifier.fillMaxWidth().height(72.dp), filled = true,
                )
                ValueRow("PLUG IP", settings.plugIp) { editor = Editor.IP }
                ToggleRow("SIMULATED PLUG", settings.fakePlug) {
                    model.edit { it.copy(fakePlug = !it.fakePlug) }
                }
                ToggleRow(
                    "PLUG LED (RED)", settings.ledOn,
                    note = if (plug.ledUnsupported) "NOT SUPPORTED BY THIS PLUG" else null,
                ) { model.edit { it.copy(ledOn = !it.ledOn) } }
                ToggleRow("STAY OFF AFTER POWER LOSS", settings.initialStateOff) {
                    model.edit { it.copy(initialStateOff = !it.initialStateOff) }
                }

                Section("EXPOSURE")
                ValueRow("FOCUS AUTO OFF", "${settings.focusTimeoutSeconds} s") {
                    editor = Editor.FOCUS_TIMEOUT
                }
                ValueRow("RELAY OFFSET", "${signed(settings.relayOffsetMs)} ms") {
                    editor = Editor.RELAY_OFFSET
                }
                ToggleRow("4 s COUNT-IN", settings.countIn) {
                    model.edit { it.copy(countIn = !it.countIn) }
                }
                ToggleRow("VOLUME KEYS = START / STOP", settings.volumeKeys) {
                    model.edit { it.copy(volumeKeys = !it.volumeKeys) }
                }

                Section("SCREEN")
                BrightnessRow(model, settings)

                Section("SOUND")
                VolumeRow(model)
                ToggleRow("1 s METRONOME", settings.metronome) {
                    model.edit { it.copy(metronome = !it.metronome) }
                }
                ToggleRow("START / END BEEP", settings.startEndBeep) {
                    model.edit { it.copy(startEndBeep = !it.startEndBeep) }
                }
                Spacer(Modifier.height(48.dp))
            }
        }
        search?.let { SearchPanel(model, it) }
        when (editor) {
            Editor.NONE -> Unit
            Editor.IP -> DarkroomKeypad(
                title = "PLUG IP",
                unit = "",
                initial = settings.plugIp,
                hint = "PREV ${settings.plugIp} · LOCAL ONLY",
                maxLength = 15,
                maxPoints = 3,
                isValid = { PrivateIpv4.isAllowed(it) },
                onConfirm = { ip ->
                    model.edit { it.copy(plugIp = ip) }
                    closeEditor()
                },
                onDismiss = closeEditor,
            )
            Editor.FOCUS_TIMEOUT -> DarkroomPicker(
                title = "FOCUS AUTO OFF",
                options = FOCUS_TIMEOUTS.map { it to "$it s" },
                selected = settings.focusTimeoutSeconds,
                onSelect = { seconds ->
                    model.edit { it.copy(focusTimeoutSeconds = seconds) }
                    closeEditor()
                },
                onDismiss = closeEditor,
            )
            Editor.RELAY_OFFSET -> DarkroomKeypad(
                title = "RELAY OFFSET",
                unit = "ms",
                hint = "PREV ${signed(settings.relayOffsetMs)} ms · ±${ExposureTiming.MAX_RELAY_OFFSET_MS} · + ADDS TIME",
                maxLength = 4,
                signed = true,
                isValid = { text ->
                    val value = text.toIntOrNull()
                    value != null && abs(value) <= ExposureTiming.MAX_RELAY_OFFSET_MS
                },
                onConfirm = { text ->
                    model.edit { it.copy(relayOffsetMs = text.toInt()) }
                    closeEditor()
                },
                onDismiss = closeEditor,
            )
        }
    }
}

@Composable
private fun SearchPanel(model: MainViewModel, search: PlugSearch) {
    DarkroomDialog("FIND PLUG", model::closeSearch) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            when (search) {
                PlugSearch.Running -> SearchText("SEARCHING THIS WI-FI ...")
                is PlugSearch.Done -> {
                    search.plugs.forEach { plug ->
                        Label(plug.name, 18.dp, Modifier.fillMaxWidth(), align = TextAlign.Center)
                        DarkroomButton(
                            "USE ${plug.ip}", 26.dp, { model.usePlug(plug) },
                            Modifier.fillMaxWidth().height(88.dp), filled = true,
                        )
                    }
                    if (search.ownIp == null) {
                        SearchText("THE PHONE IS NOT ON WI-FI")
                    } else if (search.plugs.isEmpty()) {
                        SearchText(
                            "NO SHELLY PLUG FOUND\nPHONE ADDRESS ${search.ownIp}\n" +
                                "THE PLUG MUST BE ON THE SAME WI-FI",
                        )
                    }
                    DarkroomButton(
                        "SEARCH AGAIN", 20.dp, model::findPlug,
                        Modifier.fillMaxWidth().height(64.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun SearchText(text: String) =
    Label(text, 18.dp, Modifier.fillMaxWidth(), Darkroom.Dim, TextAlign.Center, maxLines = 5)

private fun signed(value: Int) = when {
    value > 0 -> "+$value"
    value < 0 -> "−${abs(value)}"
    else -> "0"
}

@Composable
private fun Section(title: String) {
    Spacer(Modifier.height(20.dp))
    Label(title, 14.dp, color = Darkroom.Dim)
    Spacer(Modifier.height(4.dp))
    Box(Modifier.fillMaxWidth().height(1.dp).background(Darkroom.Dark))
}

@Composable
private fun SettingRow(name: String, note: String? = null, control: @Composable () -> Unit) {
    Row(
        Modifier.fillMaxWidth().height(76.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Label(name, 17.dp, maxLines = 2)
            if (note != null) Label(note, 12.dp, color = Darkroom.Dim, maxLines = 2)
        }
        control()
    }
}

@Composable
private fun ValueRow(name: String, value: String, onClick: () -> Unit) = SettingRow(name) {
    DarkroomButton(value, 18.dp, onClick, Modifier.width(168.dp).height(56.dp))
}

@Composable
private fun ToggleRow(name: String, on: Boolean, note: String? = null, onToggle: () -> Unit) =
    SettingRow(name, note) {
        DarkroomButton(
            if (on) "ON" else "OFF", 18.dp, onToggle,
            Modifier.width(96.dp).height(56.dp), filled = on,
        )
    }

@Composable
private fun StepperRow(name: String, value: String, note: String?, onStep: (Int) -> Unit) =
    SettingRow(name, note) {
        DarkroomButton("−", 32.dp, { onStep(-1) }, Modifier.size(60.dp, 56.dp))
        Label(value, 18.dp, Modifier.width(64.dp), align = TextAlign.Center)
        DarkroomButton("+", 32.dp, { onStep(1) }, Modifier.size(60.dp, 56.dp))
    }

@Composable
private fun BrightnessRow(model: MainViewModel, settings: AppSettings) {
    val percent = (settings.brightness * 100).roundToInt()
    StepperRow("BRIGHTNESS", "$percent%", null) { direction ->
        val next = if (direction > 0) {
            BRIGHTNESS_LEVELS.firstOrNull { it > percent }
        } else {
            BRIGHTNESS_LEVELS.lastOrNull { it < percent }
        }
        if (next != null) model.edit { it.copy(brightness = next / 100f) }
    }
}

@Composable
private fun VolumeRow(model: MainViewModel) {
    var volume by remember { mutableIntStateOf(model.sound.volume) }
    val note = if (volume == 0) "MEDIA VOLUME IS 0: NO BEEPS" else null
    StepperRow("VOLUME", "$volume/${model.sound.maxVolume}", note) { direction ->
        model.sound.setVolume(volume + direction)
        volume = model.sound.volume
    }
}
