package cz.kubav.darkroomtimer.ui

import android.os.Build
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cz.kubav.darkroomtimer.AppContainer
import cz.kubav.darkroomtimer.core.ClockTime
import cz.kubav.darkroomtimer.core.Diagnostics
import cz.kubav.darkroomtimer.core.ExposureTiming
import cz.kubav.darkroomtimer.core.FStop
import cz.kubav.darkroomtimer.core.LengthUnit
import cz.kubav.darkroomtimer.core.Negative
import cz.kubav.darkroomtimer.core.NewSize
import cz.kubav.darkroomtimer.core.PrintSize
import cz.kubav.darkroomtimer.core.StopStep
import cz.kubav.darkroomtimer.core.StripSetup
import cz.kubav.darkroomtimer.core.StripTest
import cz.kubav.darkroomtimer.engine.DevState
import cz.kubav.darkroomtimer.engine.DevTimer
import cz.kubav.darkroomtimer.engine.EnlargerState
import cz.kubav.darkroomtimer.engine.Phase
import cz.kubav.darkroomtimer.engine.PlugLink
import cz.kubav.darkroomtimer.plug.FoundPlug
import cz.kubav.darkroomtimer.settings.AppSettings
import cz.kubav.darkroomtimer.settings.Tab
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class Overlay {
    NONE, SETTINGS, BASE, TIME_KEYPAD, STRIP_SETUP, STRIP_STEP, LEAVE_TEST, DEV_TIME, DEV_KEYPAD,
    NEW_SIZE, OLD_TIME, PAPER, PAPER_WIDTH, PAPER_HEIGHT, CROP_SIDE,
}

sealed interface PlugSearch {
    data object Running : PlugSearch

    /** [ownIp] is null when the phone is not on Wi-Fi. */
    data class Done(val ownIp: String?, val plugs: List<FoundPlug>) : PlugSearch
}

/** What is on screen beyond the persisted settings. */
data class ScreenState(
    val offsetUnits: Int = 0,
    val coarseLinearStep: Boolean = false,
    val devStep: Int = 5,
    val overlay: Overlay = Overlay.NONE,
    /** Row chosen as the best strip of a finished test. */
    val pickedStrip: Int? = null,
    /** Where the user wants to go while a test is running. */
    val leaveTo: Tab? = null,
    val limitNotice: String? = null,
    /** Kept while the app runs, so CANCEL loses nothing. */
    val newSize: NewSize = NewSize(),
    /** The paper list is open for the old print, not for the new one. */
    val paperOfOld: Boolean = false,
    /** Entered, while the height is still missing. */
    val paperWidth: Double = 0.0,
)

class MainViewModel(private val container: AppContainer) : ViewModel() {
    private val enlarger = container.enlarger
    private val strips = container.strips
    private val devTimer = container.dev
    private val _screen = MutableStateFlow(ScreenState())
    private var startLockedUntil = 0L

    init {
        // The process can outlive a closed app. Work in progress stays on screen.
        val working = enlarger.state.value.stoppable || strips.test.value?.running == true ||
            devTimer.state.value.running
        if (!working) container.update { it.copy(tab = Tab.FOCUS) }
        viewModelScope.launch {
            var failed = false
            enlarger.state.collect {
                // OFF sits where START is: a tap meant for OFF must not light the lamp.
                if (failed && it.phase != Phase.StopFailed) lockStart(OFF_LOCK_MS)
                failed = it.phase == Phase.StopFailed
            }
        }
    }

    val screen: StateFlow<ScreenState> = _screen.asStateFlow()
    val settings: StateFlow<AppSettings?> = container.settings
    val plug: StateFlow<EnlargerState> = enlarger.state
    val stripTest: StateFlow<StripTest?> = strips.test
    val gapEndsAtMs: StateFlow<Long?> = strips.gapEndsAtMs
    val dev: StateFlow<DevState> = devTimer.state
    val sound = container.sound

    fun now(): Long = container.clock()

    fun targetSeconds(s: AppSettings, screen: ScreenState): Double =
        if (s.linear) s.baseSeconds else FStop.exposureSeconds(s.baseSeconds, screen.offsetUnits)

    // region Main button and keys

    fun mainButton() {
        val s = settings.value ?: return
        when {
            canStop -> stop()
            s.tab == Tab.DEV -> pressDev()
            now() < startLockedUntil -> Unit
            s.tab == Tab.PRINT ->
                enlarger.start(targetSeconds(s, _screen.value), s.relayOffsetMs, s.countIn)
            s.tab == Tab.TEST_STRIP ->
                strips.fireNext(s.baseSeconds, s.stripSetup, s.relayOffsetMs, s.countIn)?.let(::limit)
        }
    }

    /**
     * USE, SET and DONE sit where START appears next, so the second tap of a double tap would
     * light the lamp. STOP is never locked.
     */
    private fun lockStart(ms: Long = START_LOCK_MS) {
        startLockedUntil = maxOf(startLockedUntil, now() + ms)
    }

    /** Turning a tablet moves the buttons under the finger. */
    fun layoutChanged() = lockStart()

    /** Keys never switch the focus light on, only off. */
    fun trigger() {
        val s = settings.value ?: return
        if (s.tab == Tab.FOCUS && plug.value.phase == Phase.Focus) enlarger.stop() else mainButton()
    }

    /** The lamp is working, or AUTO is about to light it. */
    val canStop get() = plug.value.stoppable || gapEndsAtMs.value != null

    fun stop() = if (canStop) strips.stop() else enlarger.stop()

    fun toggleFocus() {
        val lit = plug.value.phase == Phase.Focus || plug.value.output == true
        if (!lit && now() < startLockedUntil) return
        enlarger.toggleFocus(settings.value?.focusTimeoutSeconds ?: return)
    }

    fun lightIsOff() = enlarger.lightIsOff()
    fun acknowledgePaper() = enlarger.acknowledgePaper()
    fun disableAutoTimers() = enlarger.disableAutoTimers()
    fun dismissNotice(id: Long) = enlarger.dismissNotice(id)
    fun setForeground(active: Boolean) = container.setForeground(active)

    /** Behind another app the focus light goes off and AUTO lights no further strip. */
    fun setVisible(visible: Boolean) {
        container.visible = visible
        if (visible) {
            enlarger.retryOff()
        } else {
            leaveFocus()
        }
        strips.setForeground(visible)
    }

    /** The focus light never stays on behind another screen. */
    private fun leaveFocus() {
        if (settings.value?.tab == Tab.FOCUS) enlarger.stop()
    }

    // endregion
    // region Adjustments, locked while the lamp is working

    private val editable get() = !canStop

    fun selectTab(tab: Tab) {
        val current = settings.value?.tab
        if (current == null || tab == current) return
        if (stripTest.value?.running == true) {
            // A half-exposed strip is under the lamp: ask before giving it up.
            return setScreen { it.copy(overlay = Overlay.LEAVE_TEST, leaveTo = tab) }
        }
        if (current == Tab.FOCUS) leaveFocus() else if (!editable) return
        goTo(tab)
    }

    private fun goTo(tab: Tab) {
        lockStart()
        edit { it.copy(tab = tab) }
    }

    /** The answer END TEST STRIP: lamp off, finished strips kept, then the requested screen. */
    fun endTestAndLeave() {
        val tab = _screen.value.leaveTo ?: return
        if (editable) strips.end() else stop()
        close()
        goTo(tab)
    }

    /** The time printed on − or +; null in seconds mode and at a limit. */
    fun steppedSeconds(s: AppSettings, screen: ScreenState, direction: Int, inPrint: Boolean): Double? =
        if (s.linear) {
            null
        } else {
            ExposureTiming.stepped(
                s.baseSeconds, if (inPrint) screen.offsetUnits else 0, direction * s.step.units,
                movesBase = !inPrint,
            )
        }

    /** One step of − or +. False when nothing changed, so a held button stops repeating. */
    fun adjust(direction: Int): Boolean {
        val s = settings.value ?: return false
        if (!editable) return false
        if (s.linear) {
            val delta = if (_screen.value.coarseLinearStep) 1.0 else 0.1
            return setBase(ExposureTiming.round2(s.baseSeconds + direction * delta))
        }
        if (_screen.value.overlay == Overlay.BASE) {
            // Not rounded, so stepping back returns to exactly the same time.
            return setBase(FStop.exposureSeconds(s.baseSeconds, direction * s.step.units))
        }
        val next = _screen.value.offsetUnits + direction * s.step.units
        val allowed = when {
            abs(next) > FStop.MAX_OFFSET_UNITS -> {
                limit("OFFSET LIMIT ±5 STOPS")
                false
            }
            else -> withinTarget(FStop.exposureSeconds(s.baseSeconds, next))
        }
        if (allowed) setScreen { it.copy(offsetUnits = next) }
        return allowed
    }

    private fun withinTarget(seconds: Double): Boolean {
        val plan = ExposureTiming.plan(seconds, 0)
        if (plan is ExposureTiming.Plan.Blocked) limit(plan.reason)
        return plan is ExposureTiming.Plan.Ready
    }

    private fun setBase(seconds: Double): Boolean {
        val s = settings.value ?: return false
        val max = ExposureTiming.maxBase(s.linear)
        if (seconds > max) {
            limit("TIME MAX ${ExposureTiming.formatSeconds(max)} s")
            return false
        }
        if (!withinTarget(seconds)) return false
        edit { it.copy(baseSeconds = seconds) }
        val exposure = FStop.exposureSeconds(seconds, _screen.value.offsetUnits)
        if (ExposureTiming.plan(exposure, 0) is ExposureTiming.Plan.Blocked) {
            setScreen { it.copy(offsetUnits = 0) }
            limit("OFFSET RESET TO 0")
        }
        return true
    }

    fun selectStep(step: StopStep) {
        if (editable) edit { it.copy(step = step) }
    }

    fun selectLinearStep(coarse: Boolean) {
        if (editable) setScreen { it.copy(coarseLinearStep = coarse) }
    }

    /** Keeps the time on screen; an offset in PRINT becomes part of it. */
    fun selectLinear(linear: Boolean) {
        val s = settings.value ?: return
        if (!editable || linear == s.linear) return
        val inPrint = _screen.value.overlay != Overlay.BASE
        val time = if (inPrint) targetSeconds(s, _screen.value) else s.baseSeconds
        val max = ExposureTiming.maxBase(linear)
        if (time > max) return limit("TIME MAX ${ExposureTiming.formatSeconds(max)} s")
        setScreen { it.copy(offsetUnits = 0) }
        edit { it.copy(linear = linear, baseSeconds = ExposureTiming.round2(time)) }
    }

    /** From the keypad; the value is already range checked. */
    fun setTime(seconds: Double) {
        if (editable) setBase(seconds)
        close()
    }

    // endregion
    // region NEW PRINT SIZE

    /** From the time keypad. Starts with the time that is set, not with a half-typed one. */
    fun openNewSize() {
        val s = settings.value ?: return
        if (!editable) return
        val seconds = if (s.tab == Tab.PRINT) targetSeconds(s, _screen.value) else s.baseSeconds
        setScreen { it.copy(newSize = it.newSize.copy(oldSeconds = seconds, negative = s.newSize.negative)) }
        open(Overlay.NEW_SIZE)
    }

    fun setOldTime(seconds: Double) {
        setScreen { it.copy(newSize = it.newSize.copy(oldSeconds = seconds)) }
        close()
    }

    fun selectNegative(negative: Negative) {
        setScreen { it.copy(newSize = it.newSize.copy(negative = negative)) }
        edit { it.copy(newSize = it.newSize.copy(negative = negative)) }
    }

    fun stepAperture(ofOld: Boolean, direction: Int) =
        setScreen { it.copy(newSize = it.newSize.withAperture(ofOld, direction)) }

    /** The list opens with the unit of the paper it is about. */
    fun openPapers(ofOld: Boolean) {
        selectUnit(_screen.value.newSize.size(ofOld).unit)
        setScreen { it.copy(paperOfOld = ofOld) }
        open(Overlay.PAPER)
    }

    /** Changes the list, not the paper already chosen. */
    fun selectUnit(unit: LengthUnit) = edit { it.copy(newSize = it.newSize.copy(unit = unit)) }

    fun selectPaper(size: PrintSize) = setScreen { it.copy(newSize = it.newSize.withSize(it.paperOfOld, size)) }

    /** The first tap takes the remembered size, the next one edits it. */
    fun ownPaper() {
        val memory = settings.value?.newSize ?: return
        val own = memory.own(memory.unit)
        if (own != null && _screen.value.newSize.size(_screen.value.paperOfOld) != own) {
            selectPaper(own)
        } else {
            open(Overlay.PAPER_WIDTH)
        }
    }

    fun setPaperWidth(width: Double) {
        setScreen { it.copy(paperWidth = width) }
        open(Overlay.PAPER_HEIGHT)
    }

    fun setPaperHeight(height: Double) {
        val memory = settings.value?.newSize ?: return
        val own = PrintSize.Paper(memory.unit, _screen.value.paperWidth, height)
        edit { it.copy(newSize = it.newSize.withOwn(own)) }
        selectPaper(own)
        close()
    }

    fun setCrop(longSide: Double) {
        val memory = settings.value?.newSize ?: return
        selectPaper(PrintSize.Crop(memory.unit, longSide))
        close()
    }

    /** DONE sits over USE: the second tap of a double tap must not change BASE. */
    fun donePaper() {
        if (now() >= startLockedUntil) close()
    }

    /** The estimate becomes BASE, without an offset. Back to PRINT or to the BASE panel of TEST. */
    fun useNewSize() {
        val s = settings.value ?: return
        val size = _screen.value.newSize
        if (!editable || now() < startLockedUntil || size.problem(s.linear) != null) return
        lockStart()
        edit { it.copy(baseSeconds = ExposureTiming.round2(size.seconds)) }
        val back = if (s.tab == Tab.TEST_STRIP) Overlay.BASE else Overlay.NONE
        setScreen { it.copy(offsetUnits = 0, overlay = back) }
    }

    // endregion
    // region Test strip

    fun editStrip(change: (StripSetup) -> StripSetup) = edit { it.copy(strip = change(it.strip)) }

    /** From the keypad; the value is already range checked. */
    fun setStripStep(seconds: Double) {
        editStrip { it.copy(linearStep = seconds, stepIsBase = false) }
        close()
    }

    /** Results can be picked once no more strips will be fired. Tapping again unpicks. */
    fun pickStrip(index: Int) {
        val test = stripTest.value ?: return
        if (!editable || test.running || index >= test.fired) return
        setScreen { it.copy(pickedStrip = index.takeIf { i -> i != it.pickedStrip }) }
    }

    /** Takes the picked strip to PRINT as the new BASE. The results stay available. */
    fun usePickedStrip() {
        val row = _screen.value.pickedStrip?.let { stripTest.value?.rows?.getOrNull(it) } ?: return
        if (!editable) return
        val base = ExposureTiming.round2(row.targetSeconds)
        val linear = stripTest.value?.setup?.linear == true
        val max = ExposureTiming.maxBase(linear)
        if (base > max) return limit("TIME MAX ${ExposureTiming.formatSeconds(max)} s")
        lockStart()
        setScreen { it.copy(offsetUnits = 0, pickedStrip = null) }
        edit { it.copy(baseSeconds = base, linear = linear, tab = Tab.PRINT) }
    }

    fun newTest() {
        if (!editable) return
        if (strips.clear()) setScreen { it.copy(pickedStrip = null) }
    }

    fun endTest() {
        if (editable) strips.end()
    }

    // endregion

    // region DEV

    private var repeatToggledAt = 0L

    /** One tap or key press starts, the next one stops. */
    fun pressDev() {
        devTimer.press(settings.value?.devSeconds ?: return)
    }

    /** Works while the time runs too: switched off, the current round is the last one. */
    fun toggleDevRepeat() {
        if (now() - repeatToggledAt < DevTimer.GUARD_MS) return
        repeatToggledAt = now()
        edit { it.copy(devRepeat = !it.devRepeat) }
    }

    /** Touching any time also clears DONE and STOPPED AT. */
    fun setDevSeconds(seconds: Int) {
        if (dev.value.running) return
        devTimer.clear()
        edit { it.copy(devSeconds = seconds) }
    }

    fun selectDevStep(seconds: Int) = setScreen { it.copy(devStep = seconds) }

    fun adjustDev(direction: Int): Boolean {
        val old = settings.value?.devSeconds ?: return false
        val next = ClockTime.step(old, direction, _screen.value.devStep)
        if (next == old) {
            limit("TIME ${ClockTime.format(ClockTime.MIN_SECONDS)}–${ClockTime.format(ClockTime.MAX_SECONDS)}")
            return false
        }
        setDevSeconds(next)
        return true
    }

    // endregion

    fun clearLimit() = setScreen { it.copy(limitNotice = null) }

    private fun limit(text: String) = setScreen { it.copy(limitNotice = text) }

    fun open(overlay: Overlay) {
        val phase = plug.value.phase
        val allowed = when (overlay) {
            Overlay.DEV_TIME, Overlay.DEV_KEYPAD -> !dev.value.running
            Overlay.SETTINGS -> gapEndsAtMs.value == null && phase == Phase.Idle || settings.value?.tab == Tab.FOCUS
            Overlay.BASE, Overlay.STRIP_SETUP, Overlay.STRIP_STEP -> editable && stripTest.value == null
            else -> editable
        }
        if (!allowed) return
        if (overlay == Overlay.SETTINGS) leaveFocus()
        setScreen { it.copy(overlay = overlay) }
    }

    /** Keypads opened from a panel return to it. */
    fun close() {
        val overlay = _screen.value.overlay
        if (overlay != Overlay.NONE) lockStart()
        val back = when {
            overlay == Overlay.DEV_KEYPAD -> Overlay.DEV_TIME
            overlay == Overlay.STRIP_STEP -> Overlay.STRIP_SETUP
            overlay == Overlay.NEW_SIZE -> Overlay.TIME_KEYPAD
            overlay == Overlay.OLD_TIME || overlay == Overlay.PAPER -> Overlay.NEW_SIZE
            overlay == Overlay.PAPER_WIDTH || overlay == Overlay.PAPER_HEIGHT -> Overlay.PAPER
            overlay == Overlay.CROP_SIDE -> Overlay.PAPER
            overlay == Overlay.TIME_KEYPAD && settings.value?.tab == Tab.TEST_STRIP -> Overlay.BASE
            else -> Overlay.NONE
        }
        setScreen { it.copy(overlay = back, leaveTo = null) }
    }

    // region Finding the plug

    private val _search = MutableStateFlow<PlugSearch?>(null)
    private var searchJob: Job? = null

    /** Null while the search panel is closed. */
    val search: StateFlow<PlugSearch?> = _search.asStateFlow()

    fun findPlug() {
        searchJob?.cancel()
        _search.value = PlugSearch.Running
        searchJob = viewModelScope.launch {
            val (ownIp, plugs) = container.findPlugs()
            _search.value = PlugSearch.Done(ownIp, plugs)
        }
    }

    fun closeSearch() {
        searchJob?.cancel()
        _search.value = null
    }

    fun usePlug(plug: FoundPlug) {
        closeSearch()
        edit { it.copy(plugIp = plug.ip, fakePlug = false) }
    }

    // endregion

    val appVersion: String? get() = container.appVersion

    fun diagnostics(): String {
        val state = plug.value
        val seen = settings.value?.seenPlug
        val connected = state.link == PlugLink.OK && !state.simulated
        val lastSeen = if (connected) System.currentTimeMillis() else seen?.lastSeenMs
        return Diagnostics.text(
            appVersion = appVersion,
            device = Diagnostics.device(Build.MANUFACTURER, Build.MODEL),
            android = "${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
            plug = seen,
            plugStatus = state.leftStatus,
            lastSeen = lastSeen?.let(::formatTime),
            relayOffsetMs = settings.value?.relayOffsetMs ?: 0,
            stopFailures = settings.value?.stopFailures.orEmpty(),
            formatTime = ::formatTime,
        )
    }

    private fun formatTime(ms: Long) = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.ROOT).format(Date(ms))

    fun edit(change: (AppSettings) -> AppSettings) = container.update(change)

    fun rescueBrightness() = edit { it.copy(brightness = 0.15f) }

    private fun setScreen(change: (ScreenState) -> ScreenState) {
        _screen.value = change(_screen.value)
    }

    private companion object {
        const val START_LOCK_MS = 600L
        private const val OFF_LOCK_MS = 2000L
    }
}
