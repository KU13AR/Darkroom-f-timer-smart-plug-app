package cz.kubav.darkroomtimer.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import cz.kubav.darkroomtimer.core.ClockTime
import cz.kubav.darkroomtimer.core.NewSizeMemory
import cz.kubav.darkroomtimer.core.SeenPlug
import cz.kubav.darkroomtimer.core.StopFailure
import cz.kubav.darkroomtimer.core.StopStep
import cz.kubav.darkroomtimer.core.StripSetup
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

enum class Tab { FOCUS, TEST_STRIP, PRINT, DEV }

data class AppSettings(
    val plugIp: String = "192.168.33.1",
    val fakePlug: Boolean = false,
    val brightness: Float = 0.10f,
    val focusTimeoutSeconds: Int = 300,
    val relayOffsetMs: Int = 0,
    val ledOn: Boolean = true,
    val initialStateOff: Boolean = true,
    val metronome: Boolean = true,
    val startEndBeep: Boolean = true,
    val countIn: Boolean = false,
    val volumeKeys: Boolean = false,
    /** Not stored: the app always opens on FOCUS, the first step of a print. */
    val tab: Tab = Tab.FOCUS,
    val strip: StripSetup = StripSetup(stepIsBase = true),
    /** The running or last finished test, encoded; null when there is none. */
    val stripTest: String? = null,
    /** Seconds instead of stops, for the time and for the strips. */
    val linear: Boolean = false,
    /** The one time shared by PRINT and TEST STRIP. */
    val baseSeconds: Double = 10.0,
    /** For − and + at the time; the strips have their own step. */
    val step: StopStep = StopStep.HALF,
    val devSeconds: Int = 60,
    val devRepeat: Boolean = false,
    val newSize: NewSizeMemory = NewSizeMemory(),
    /** For the diagnostics while the plug is offline. */
    val seenPlug: SeenPlug? = null,
    /** The last few STOP FAILED screens, oldest first. */
    val stopFailures: List<StopFailure> = emptyList(),
) {
    val stripSetup: StripSetup get() = strip.copy(linear = linear)
}

private val Context.store: DataStore<Preferences> by preferencesDataStore("darkroom")

class SettingsRepository(context: Context) {
    private val store = context.applicationContext.store

    val settings: Flow<AppSettings> = store.data.map { p ->
        val d = AppSettings()
        AppSettings(
            plugIp = p[IP] ?: d.plugIp,
            fakePlug = p[FAKE] ?: d.fakePlug,
            brightness = p[BRIGHTNESS] ?: d.brightness,
            focusTimeoutSeconds = p[FOCUS_TIMEOUT] ?: d.focusTimeoutSeconds,
            relayOffsetMs = p[RELAY_OFFSET] ?: d.relayOffsetMs,
            ledOn = p[LED_ON] ?: d.ledOn,
            // On only for new installs: an older one keeps what it had.
            initialStateOff = p[INITIAL_OFF] ?: p.asMap().isEmpty(),
            metronome = p[METRONOME] ?: d.metronome,
            startEndBeep = p[START_END] ?: d.startEndBeep,
            countIn = p[COUNT_IN] ?: d.countIn,
            volumeKeys = p[VOLUME_KEYS] ?: d.volumeKeys,
            strip = StripSetup(
                count = p[STRIP_COUNT]?.takeIf { it in StripSetup.COUNTS } ?: d.strip.count,
                step = pick(p[STRIP_STEP], d.strip.step),
                anchor = pick(p[STRIP_ANCHOR], d.strip.anchor),
                mode = pick(p[STRIP_MODE], d.strip.mode),
                auto = p[STRIP_AUTO] ?: d.strip.auto,
                gapSeconds = p[STRIP_GAP]?.takeIf { it in StripSetup.GAPS } ?: d.strip.gapSeconds,
            ).withStoredStep(p[STRIP_LINEAR_STEP], p[STRIP_STEP_IS_BASE]),
            stripTest = p[STRIP_TEST],
            linear = p[LINEAR] ?: d.linear,
            baseSeconds = p[OLD_LINEAR_SECONDS]?.takeIf { p[LINEAR] == true } ?: p[BASE] ?: d.baseSeconds,
            step = pick(p[STEP], d.step),
            devSeconds = p[DEV_SECONDS]?.takeIf { it in ClockTime.MIN_SECONDS..ClockTime.MAX_SECONDS }
                ?: d.devSeconds,
            devRepeat = p[DEV_REPEAT] ?: d.devRepeat,
            newSize = p[NEW_SIZE]?.let(NewSizeMemory::decode) ?: d.newSize,
            seenPlug = p[PLUG_SEEN]?.let { SeenPlug(p[PLUG_MODEL], p[PLUG_FIRMWARE], it) },
            stopFailures = p[STOP_FAILURES]?.let(StopFailure::decode) ?: d.stopFailures,
        )
    }

    suspend fun save(s: AppSettings) {
        store.edit { it.write(s) }
    }

    private fun MutablePreferences.write(s: AppSettings) {
        this[IP] = s.plugIp
        this[FAKE] = s.fakePlug
        this[BRIGHTNESS] = s.brightness
        this[FOCUS_TIMEOUT] = s.focusTimeoutSeconds
        this[RELAY_OFFSET] = s.relayOffsetMs
        this[LED_ON] = s.ledOn
        this[INITIAL_OFF] = s.initialStateOff
        this[METRONOME] = s.metronome
        this[START_END] = s.startEndBeep
        this[COUNT_IN] = s.countIn
        this[VOLUME_KEYS] = s.volumeKeys
        remove(OLD_TAB)
        this[STRIP_COUNT] = s.strip.count
        this[STRIP_STEP] = s.strip.step.name
        this[STRIP_ANCHOR] = s.strip.anchor.name
        this[STRIP_MODE] = s.strip.mode.name
        this[STRIP_LINEAR_STEP] = s.strip.linearStep
        this[STRIP_STEP_IS_BASE] = s.strip.stepIsBase
        this[STRIP_AUTO] = s.strip.auto
        this[STRIP_GAP] = s.strip.gapSeconds
        put(STRIP_TEST, s.stripTest)
        this[LINEAR] = s.linear
        this[BASE] = s.baseSeconds
        remove(OLD_LINEAR_SECONDS)
        this[STEP] = s.step.name
        this[DEV_SECONDS] = s.devSeconds
        this[DEV_REPEAT] = s.devRepeat
        this[NEW_SIZE] = s.newSize.encode()
        put(PLUG_SEEN, s.seenPlug?.lastSeenMs)
        put(PLUG_MODEL, s.seenPlug?.model)
        put(PLUG_FIRMWARE, s.seenPlug?.firmware)
        this[STOP_FAILURES] = StopFailure.encode(s.stopFailures)
    }

    private fun <T> MutablePreferences.put(key: Preferences.Key<T>, value: T?) {
        if (value != null) this[key] = value else remove(key)
    }

    private inline fun <reified T : Enum<T>> pick(name: String?, default: T): T =
        enumValues<T>().find { it.name == name } ?: default

    private companion object {
        val IP = stringPreferencesKey("plug_ip")
        val FAKE = booleanPreferencesKey("fake_plug")
        val BRIGHTNESS = floatPreferencesKey("brightness")
        val FOCUS_TIMEOUT = intPreferencesKey("focus_timeout")
        val RELAY_OFFSET = intPreferencesKey("relay_offset_ms")
        val LED_ON = booleanPreferencesKey("led_on")
        val INITIAL_OFF = booleanPreferencesKey("initial_state_off")
        val METRONOME = booleanPreferencesKey("metronome")
        val START_END = booleanPreferencesKey("start_end_beep")
        val COUNT_IN = booleanPreferencesKey("count_in")
        val VOLUME_KEYS = booleanPreferencesKey("volume_keys")
        val OLD_TAB = stringPreferencesKey("tab")
        val STRIP_COUNT = intPreferencesKey("strip_count")
        val STRIP_STEP = stringPreferencesKey("strip_step")
        val STRIP_ANCHOR = stringPreferencesKey("strip_anchor")
        val STRIP_MODE = stringPreferencesKey("strip_mode")
        val STRIP_LINEAR_STEP = doublePreferencesKey("strip_linear_step")
        val STRIP_STEP_IS_BASE = booleanPreferencesKey("strip_step_is_base")
        val STRIP_AUTO = booleanPreferencesKey("strip_auto")
        val STRIP_GAP = intPreferencesKey("strip_gap")
        val STRIP_TEST = stringPreferencesKey("strip_test")
        val LINEAR = booleanPreferencesKey("linear")
        val BASE = doublePreferencesKey("base_seconds")

        /** Linear mode used to keep its own time. */
        val OLD_LINEAR_SECONDS = doublePreferencesKey("linear_seconds")
        val STEP = stringPreferencesKey("step")
        val DEV_SECONDS = intPreferencesKey("dev_seconds")
        val DEV_REPEAT = booleanPreferencesKey("dev_repeat")
        val NEW_SIZE = stringPreferencesKey("new_size")
        val PLUG_SEEN = longPreferencesKey("plug_seen_ms")
        val PLUG_MODEL = stringPreferencesKey("plug_model")
        val PLUG_FIRMWARE = stringPreferencesKey("plug_firmware")
        val STOP_FAILURES = stringPreferencesKey("stop_failures")
    }
}
