package cz.kubav.darkroomtimer

import android.app.Application
import android.net.ConnectivityManager
import android.os.SystemClock
import cz.kubav.darkroomtimer.core.SeenPlug
import cz.kubav.darkroomtimer.core.StopFailure
import cz.kubav.darkroomtimer.core.StopOutcome
import cz.kubav.darkroomtimer.core.StripTest
import cz.kubav.darkroomtimer.engine.Cue
import cz.kubav.darkroomtimer.engine.DevTimer
import cz.kubav.darkroomtimer.engine.EnlargerController
import cz.kubav.darkroomtimer.engine.PlugLink
import cz.kubav.darkroomtimer.engine.PlugPreferences
import cz.kubav.darkroomtimer.engine.StripSequencer
import cz.kubav.darkroomtimer.plug.EnlargerPlugClient
import cz.kubav.darkroomtimer.plug.FakeEnlargerPlugClient
import cz.kubav.darkroomtimer.plug.FoundPlug
import cz.kubav.darkroomtimer.plug.PlugFinder
import cz.kubav.darkroomtimer.plug.ShellyRpcPlugClient
import cz.kubav.darkroomtimer.plug.WifiSocketFactory
import cz.kubav.darkroomtimer.settings.AppSettings
import cz.kubav.darkroomtimer.settings.SettingsRepository
import cz.kubav.darkroomtimer.settings.Tab
import cz.kubav.darkroomtimer.sound.SoundPlayer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

class DarkroomApp : Application() {
    val container by lazy { AppContainer(this) }
}

/** Manual DI. Lives as long as the process, so an exposure survives the activity. */
class AppContainer(app: Application) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val repository = SettingsRepository(app)
    private val wifi by lazy {
        WifiSocketFactory(app.getSystemService(ConnectivityManager::class.java)) {
            scope.launch { enlarger.retryOff() }
        }
    }
    private val saves = Channel<AppSettings>(Channel.CONFLATED)
    private val _settings = MutableStateFlow<AppSettings?>(null)

    /** Null until loaded from disk. */
    val settings: StateFlow<AppSettings?> = _settings.asStateFlow()

    val clock: () -> Long = { SystemClock.elapsedRealtime() }
    val sound = SoundPlayer(app)
    val appVersion: String? = app.packageManager.getPackageInfo(app.packageName, 0).versionName
    /** False behind another app or a locked screen. */
    var visible = false
    private var startedScreens = 0

    val enlarger: EnlargerController = EnlargerController(
        scope = scope,
        clock = clock,
        cue = ::onCue,
        client = clientFor(AppSettings()),
        onStopFailure = ::logStopFailure,
    )
    val strips = StripSequencer(enlarger, scope, clock, ::onCue)
    val dev = DevTimer(scope, clock, ::onCue) { _settings.value?.devRepeat == true }
    private val finder by lazy { PlugFinder(wifi) }

    init {
        scope.launch {
            val loaded = repository.settings.first()
            apply(AppSettings(), loaded)
            strips.restore(loaded.stripTest?.let(StripTest::decode))
            _settings.value = loaded
            launch {
                strips.test.collect { test -> update { it.copy(stripTest = test?.encode()) } }
            }
            launch { rememberPlug() }
            for (s in saves) repository.save(s)
        }
    }

    /** Saved when the plug connects and when it is lost, not on every poll. */
    private suspend fun rememberPlug() {
        var connected = false
        enlarger.state.map { s -> s.device.takeIf { s.link == PlugLink.OK && !s.simulated } }
            .distinctUntilChanged()
            .collect { device ->
                if (device != null) {
                    val seen = SeenPlug(device.model, device.firmware, System.currentTimeMillis())
                    update { it.copy(seenPlug = seen) }
                } else if (connected) {
                    val now = System.currentTimeMillis()
                    update { it.copy(seenPlug = it.seenPlug?.copy(lastSeenMs = now)) }
                }
                connected = device != null
            }
    }

    /** The phone's Wi-Fi address and the plugs found around it. */
    suspend fun findPlugs(): Pair<String?, List<FoundPlug>> {
        val own = wifi.ownIp() ?: return null to emptyList()
        return own to finder.search(PlugFinder.neighbours(own))
    }

    fun update(change: (AppSettings) -> AppSettings) {
        val old = _settings.value ?: return
        var new = change(old)
        // Another plug: the old details would be wrong.
        if (new.plugIp != old.plugIp) new = new.copy(seenPlug = null)
        if (new == old) return
        _settings.value = new
        apply(old, new)
        saves.trySend(new)
    }

    /**
     * Counted, because after an update Android can start a new screen before it stops the old one;
     * the late stop must not end the polling.
     */
    fun setForeground(active: Boolean) {
        startedScreens += if (active) 1 else -1
        enlarger.setForeground(startedScreens > 0)
    }

    private fun apply(old: AppSettings, new: AppSettings) {
        enlarger.setPreferences(PlugPreferences(new.ledOn, new.initialStateOff))
        if (old.plugIp != new.plugIp || old.fakePlug != new.fakePlug) {
            enlarger.setClient(clientFor(new))
        }
    }

    private fun clientFor(s: AppSettings): EnlargerPlugClient =
        if (s.fakePlug) FakeEnlargerPlugClient(clock) else ShellyRpcPlugClient(s.plugIp, wifi)

    private fun logStopFailure(retries: Int, outcome: StopOutcome) = update {
        val tab = if (it.tab == Tab.TEST_STRIP) "TEST" else it.tab.name
        val screen = tab + if (visible) "" else " (APP HIDDEN)"
        val log = StopFailure.record(it.stopFailures, System.currentTimeMillis(), screen, retries, outcome)
        it.copy(stopFailures = log)
    }

    private fun onCue(cue: Cue) {
        val s = _settings.value ?: return
        val enabled = when (cue) {
            Cue.COUNT_IN, Cue.DEV_HALF, Cue.DEV_MINUTE, Cue.DEV_ROUND, Cue.DEV_END -> true
            Cue.TICK -> s.metronome
            Cue.START, Cue.END -> s.startEndBeep
        }
        if (enabled) sound.play(cue)
    }
}
