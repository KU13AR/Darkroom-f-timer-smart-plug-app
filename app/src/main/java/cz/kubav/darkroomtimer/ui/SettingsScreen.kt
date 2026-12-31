package cz.kubav.darkroomtimer.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.requiredSize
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cz.kubav.darkroomtimer.R
import cz.kubav.darkroomtimer.core.ExposureTiming
import cz.kubav.darkroomtimer.core.PrivateIpv4
import cz.kubav.darkroomtimer.engine.EnlargerState
import cz.kubav.darkroomtimer.settings.AppSettings
import cz.kubav.darkroomtimer.ui.components.ActionButton
import cz.kubav.darkroomtimer.ui.components.DarkroomButton
import cz.kubav.darkroomtimer.ui.components.DarkroomDialog
import cz.kubav.darkroomtimer.ui.components.DarkroomKeypad
import cz.kubav.darkroomtimer.ui.components.DarkroomPicker
import cz.kubav.darkroomtimer.ui.components.Label
import cz.kubav.darkroomtimer.ui.components.LocalWide
import cz.kubav.darkroomtimer.ui.components.blockTouches
import cz.kubav.darkroomtimer.ui.components.fit
import cz.kubav.darkroomtimer.ui.theme.Darkroom
import kotlin.math.abs
import kotlin.math.roundToInt

private enum class Editor { NONE, IP, FOCUS_TIMEOUT, RELAY_OFFSET }

private const val CONTACT = "github.com/KU13AR/RedStop"
private val BRIGHTNESS_LEVELS = listOf(1, 2, 3, 5, 7, 10, 15, 20, 30, 40, 50, 60, 70, 80, 90, 100)
private val FOCUS_TIMEOUTS = listOf(60, 120, 180, 300, 420, 600)

@Composable
fun SettingsScreen(model: MainViewModel, settings: AppSettings, plug: EnlargerState) {
    val search by model.search.collectAsStateWithLifecycle()
    var editor by remember { mutableStateOf(Editor.NONE) }
    val closeEditor = { editor = Editor.NONE }
    BackHandler(enabled = editor != Editor.NONE, onBack = closeEditor)
    BackHandler(enabled = search != null, onBack = model::closeSearch)
    var copying by remember { mutableStateOf<Pair<String, String>?>(null) }
    BackHandler(enabled = copying != null) { copying = null }

    Box(Modifier.fillMaxSize().background(Darkroom.Black).blockTouches()) {
        Column(Modifier.fillMaxSize()) {
            Row(Modifier.fillMaxWidth().height(64.dp), verticalAlignment = Alignment.CenterVertically) {
                Label("SETTINGS", 24.dp, Modifier.weight(1f))
                DarkroomButton("CLOSE", 18.dp, model::close, Modifier.width(120.dp).height(56.dp))
            }
            val work: @Composable () -> Unit = {
                Section("PLUG · ${plug.leftStatus}")
                Spacer(Modifier.height(10.dp))
                DarkroomButton(
                    "FIND PLUG", 24.dp, model::findPlug,
                    Modifier.fillMaxWidth().height(72.dp), filled = plug.link in UNREACHABLE,
                )
                ValueRow("PLUG IP", settings.plugIp) { editor = Editor.IP }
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

            }
            val device: @Composable () -> Unit = {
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

                Section("SERVICE")
                ToggleRow("SIMULATED PLUG", settings.fakePlug) {
                    model.edit { it.copy(fakePlug = !it.fakePlug) }
                }

                Section("ABOUT")
                val version = model.appVersion ?: "UNKNOWN"
                Spacer(Modifier.height(fit(16.dp, wide = 6.dp)))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    // The canvas is 108 wide and its circle 50.4: this makes the circle 48 dp.
                    Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                        Image(
                            painterResource(R.drawable.ic_launcher_foreground), null,
                            Modifier.requiredSize(103.dp),
                        )
                    }
                    Spacer(Modifier.width(16.dp))
                    Column {
                        Label("RedStop", 26.dp)
                        Label("f-stop timer", 16.dp, color = Darkroom.Dim)
                    }
                    if (LocalWide.current) {
                        Label(version, 18.dp, Modifier.weight(1f), align = TextAlign.End)
                    }
                }
                // On a tablet next to the name, so that everything fits without scrolling.
                if (LocalWide.current) {
                    Spacer(Modifier.height(8.dp))
                } else {
                    SettingRow("VERSION") { Label(version, 18.dp) }
                }
                Label("Made for the darkroom community by KU13AR.", 15.dp, maxLines = 2)
                Spacer(Modifier.height(8.dp))
                Label("License: GPL-3.0. No warranty.", 15.dp)
                Spacer(Modifier.height(fit(8.dp, wide = 0.dp)))
                SettingRow("CONTACT", CONTACT) {
                    DarkroomButton(
                        "COPY", 18.dp, { copying = "CONTACT" to CONTACT },
                        Modifier.width(96.dp).height(56.dp),
                    )
                }
                SettingRow("DIAGNOSTICS") {
                    DarkroomButton(
                        "COPY", 18.dp, { copying = "DIAGNOSTICS" to model.diagnostics() },
                        Modifier.width(96.dp).height(56.dp),
                    )
                }
            }
            if (LocalWide.current) {
                Row(Modifier.weight(1f), Arrangement.spacedBy(48.dp)) {
                    Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) { work() }
                    Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) { device() }
                }
            } else {
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                    work()
                    device()
                    Spacer(Modifier.height(48.dp))
                }
            }
        }
        search?.let { SearchPanel(model, it) }
        copying?.let { (title, text) -> CopyPanel(title, text) { copying = null } }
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
                        ActionButton(
                            "USE ${plug.ip}", 26.dp, { model.usePlug(plug) },
                            Modifier.fillMaxWidth().height(88.dp),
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

/**
 * Shows the text in red first: from Android 13 on the system answers a copy with a bright panel
 * of its own, which no app can hide.
 */
@Composable
private fun CopyPanel(title: String, text: String, onDismiss: () -> Unit) {
    val context = LocalContext.current
    var copied by remember { mutableStateOf(false) }
    DarkroomDialog(title, onDismiss, dismissText = "CLOSE") {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Label(text, 16.dp, Modifier.fillMaxWidth(), maxLines = 24)
            ActionButton(
                if (copied) "COPIED" else "COPY", 32.dp,
                {
                    val clipboard = context.getSystemService(ClipboardManager::class.java)
                    clipboard.setPrimaryClip(ClipData.newPlainText(title, text))
                    copied = true
                },
                Modifier.fillMaxWidth().height(88.dp),
            )
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                SearchText("ANDROID MAY SHOW A BRIGHT PANEL")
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
    Spacer(Modifier.height(fit(20.dp, wide = 12.dp)))
    Label(title, 14.dp, color = Darkroom.Dim)
    Spacer(Modifier.height(4.dp))
    Box(Modifier.fillMaxWidth().height(1.dp).background(Darkroom.Dark))
}

@Composable
private fun SettingRow(name: String, note: String? = null, control: @Composable () -> Unit) {
    Row(
        Modifier.fillMaxWidth().height(fit(76.dp, wide = 62.dp)),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Label(name, fit(17.dp, wide = 20.dp), maxLines = 2)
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
