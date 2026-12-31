package cz.kubav.darkroomtimer.engine

import cz.kubav.darkroomtimer.core.ExposureTiming
import cz.kubav.darkroomtimer.core.StopOutcome
import cz.kubav.darkroomtimer.plug.EnlargerPlugClient
import cz.kubav.darkroomtimer.plug.PlugError
import cz.kubav.darkroomtimer.plug.PlugException
import kotlin.math.abs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull

/**
 * The exposure state machine. Pure Kotlin; must run on a single-threaded [scope].
 *
 * The plug's own timer ends every exposure. An exposure command is sent at most once per
 * [start]; anything doubtful ends with OFF and CHECK PAPER, never with a second ON.
 */
class EnlargerController(
    private val scope: CoroutineScope,
    private val clock: () -> Long,
    private val cue: (Cue) -> Unit,
    private var client: EnlargerPlugClient,
    /** Told when STOP FAILED begins and again whenever its outcome changes. */
    private val onStopFailure: (retries: Int, StopOutcome) -> Unit = { _, _ -> },
) {
    private val _state = MutableStateFlow(EnlargerState(simulated = client.simulated))
    val state: StateFlow<EnlargerState> = _state.asStateFlow()

    /** Serializes everything except STOP. */
    private val commands = Mutex()
    private var pollLoop: Job? = null
    private var idleCall: Job? = null
    private var action: Job? = null
    private var stopJob: Job? = null

    /** How often OFF was sent since the last STOP. */
    private var offAttempts = 0
    private var offSentAt = 0L

    /** A cancelled ON may still reach the plug after our OFF. */
    private var lateStart = false
    private var needsConnect = true
    private var preferences = PlugPreferences()
    private var noticeId = 0L
    private var resultListener: ((ExposureResult) -> Unit)? = null

    private val phase get() = _state.value.phase
    private val offPending get() = _state.value.offPending
    private val mayPoll get() = (phase == Phase.Idle && !offPending) || phase == Phase.Focus

    // region Connection

    /** Ignored unless the enlarger is idle. */
    fun setClient(newClient: EnlargerPlugClient) {
        if (phase != Phase.Idle) return
        if (offPending) {
            // The old address cannot be reached any more; the new plug has to confirm its own OFF.
            action?.cancel()
            stopJob?.cancel()
            onStopFailure(offAttempts - 1, StopOutcome.PLUG_CHANGED)
        }
        client = newClient
        _state.update {
            it.copy(
                offPending = false,
                simulated = newClient.simulated, ledUnsupported = false,
                link = PlugLink.CONNECTING, device = null,
            )
        }
        reconnect()
    }

    fun setPreferences(new: PlugPreferences) {
        if (new == preferences) return
        preferences = new
        if (phase == Phase.Idle && !offPending) reconnect()
    }

    fun setForeground(active: Boolean) {
        if (active == (pollLoop != null)) return
        if (active) {
            if (phase == Phase.Idle && !offPending) markConnecting()
            startPolling()
        } else {
            pollLoop?.cancel()
            pollLoop = null
        }
    }

    private fun reconnect() {
        markConnecting()
        if (pollLoop != null) startPolling()
    }

    private fun markConnecting() {
        needsConnect = true
        _state.update { it.copy(link = PlugLink.CONNECTING, output = null) }
    }

    private fun startPolling() {
        pollLoop?.cancel()
        pollLoop = scope.launch {
            while (true) {
                if (mayPoll) {
                    val call = launch { commands.withLock { pollOnce() } }
                    idleCall = call
                    call.join()
                }
                delay(POLL_INTERVAL_MS)
            }
        }
    }

    private suspend fun pollOnce() {
        if (!mayPoll) return
        try {
            if (needsConnect) connect() else applyIdleStatus(client.status().output)
        } catch (e: PlugException) {
            if (mayPoll) linkLost(e)
        }
    }

    private suspend fun connect() {
        val info = client.deviceInfo()
        if (info.gen < 2) return refuse(PlugLink.BAD_GEN1)
        if (info.authEnabled) return refuse(PlugLink.AUTH_ERROR)
        val config = try {
            client.config()
        } catch (e: PlugException) {
            if (e.error != PlugError.UNSUPPORTED) throw e
            // A Shelly that only measures, such as Plug PM, has no Switch at all.
            return refuse(PlugLink.NO_RELAY)
        }
        val output = client.status().output
        if (config.autoOn || config.autoOff) {
            applyIdleStatus(output)
            return refuse(PlugLink.AUTO_TIMER_ON, output)
        }
        val unsupported = applyPreferences(config.initialState)
        needsConnect = false
        applyIdleStatus(output)
        _state.update { it.copy(link = PlugLink.OK, ledUnsupported = unsupported, device = info) }
    }

    private fun refuse(link: PlugLink, output: Boolean? = null) =
        _state.update { it.copy(link = link, output = output) }

    /** Optional plug settings: a failure here must not block printing. */
    private suspend fun applyPreferences(initialState: String?): Boolean {
        var ledUnsupported = false
        try {
            if (preferences.initialStateOff && initialState != "off") client.setInitialStateOff()
            ledUnsupported = !client.setLed(preferences.ledOn)
        } catch (_: PlugException) {
            notice("PLUG SETTINGS NOT SAVED")
        }
        return ledUnsupported
    }

    private fun applyIdleStatus(output: Boolean) = _state.update {
        val next = if (it.phase == Phase.Focus && !output) Phase.Idle else it.phase
        it.copy(phase = next, output = output, verifyPlug = false)
    }

    private fun linkLost(e: PlugException) {
        needsConnect = true
        val link = if (e.error == PlugError.AUTH) PlugLink.AUTH_ERROR else PlugLink.OFFLINE
        _state.update {
            // The plug ends a running exposure by itself, so the lamp still counts as on.
            it.copy(link = link, output = if (it.phase is Phase.Exposing) it.output else null)
        }
    }

    fun disableAutoTimers() {
        if (phase != Phase.Idle || _state.value.link != PlugLink.AUTO_TIMER_ON) return
        scope.launch {
            commands.withLock {
                try {
                    client.disableAutoTimers()
                    pollOnce()
                } catch (e: PlugException) {
                    linkLost(e)
                }
            }
        }
    }

    // endregion
    // region START

    /**
     * [targetSeconds] is one lamp firing; the relay offset is applied to it exactly once.
     * Returns false if blocked; otherwise [onResult] is called exactly once.
     */
    fun start(
        targetSeconds: Double,
        relayOffsetMs: Int,
        countIn: Boolean = false,
        onResult: (ExposureResult) -> Unit = {},
    ): Boolean {
        if (phase != Phase.Idle && phase != Phase.Focus) return false
        val reason = startBlock()
        if (reason != null) {
            notice(reason)
            return false
        }
        val plan = when (val p = ExposureTiming.plan(targetSeconds, relayOffsetMs)) {
            is ExposureTiming.Plan.Blocked -> {
                notice(p.reason)
                return false
            }
            is ExposureTiming.Plan.Ready -> p
        }
        resultListener = onResult
        idleCall?.cancel()
        _state.update {
            it.copy(
                phase = if (countIn) {
                    Phase.CountIn(targetSeconds, clock() + COUNT_IN_BEATS * 1000L)
                } else {
                    Phase.Starting(targetSeconds, sent = false)
                },
                bulbCheck = false,
                notice = null,
            )
        }
        action = scope.launch {
            if (countIn) {
                repeat(COUNT_IN_BEATS) {
                    cue(Cue.COUNT_IN)
                    delay(1000)
                }
            }
            expose(plan)
        }
        return true
    }

    private fun startBlock(): String? {
        val s = _state.value
        return when {
            s.phase == Phase.Focus -> "FOCUS IS ON"
            s.offPending -> s.leftStatus
            s.checkPaper -> "CHECK PAPER"
            s.link != PlugLink.OK -> s.leftStatus
            s.output == true -> "ENLARGER ON"
            else -> null
        }
    }

    private suspend fun expose(plan: ExposureTiming.Plan.Ready) {
        val target = plan.targetSeconds
        setPhase(Phase.Starting(target, sent = false))
        val fired = commands.withLock {
            confirmedOff() && fire(plan.sentSeconds) { setPhase(Phase.Starting(target, sent = true)) }
        }
        if (!fired) return
        val startedAt = clock()
        _state.update { it.copy(phase = Phase.Exposing(target, startedAt), output = true) }
        var plugTimerMissing = false
        coroutineScope {
            val cues = launch { playCues(target, startedAt) }
            plugTimerMissing = watchExposure(plan.sentSeconds, startedAt)
            cues.join()
        }
        setPhase(Phase.Verifying(target))
        verifyEnd(plugTimerMissing)
    }

    /** False (and back to idle) when OFF cannot be confirmed. Nothing has been fired yet. */
    private suspend fun confirmedOff(): Boolean {
        val output = try {
            client.status().output
        } catch (e: PlugException) {
            linkLost(e)
            setPhase(Phase.Idle)
            notice("NOT STARTED · NO ANSWER")
            report(ExposureResult.NOT_STARTED)
            return false
        }
        if (output) {
            _state.update { it.copy(phase = Phase.Idle, output = true) }
            notice("ENLARGER ON")
            report(ExposureResult.NOT_STARTED)
        }
        return !output
    }

    /** Sends ON once. On any doubt switches off and asks for a paper check. */
    private suspend fun fire(sentSeconds: Double, onSending: () -> Unit): Boolean {
        onSending()
        val wasOn = try {
            client.switchOn(sentSeconds)
        } catch (e: PlugException) {
            if (e.error == PlugError.NOT_SENT || e.error == PlugError.AUTH) {
                linkLost(e)
                setPhase(Phase.Idle)
                notice("NOT STARTED · NO ANSWER")
                report(ExposureResult.NOT_STARTED)
            } else {
                _state.update { it.copy(phase = Phase.Unknown, output = null, checkPaper = true) }
                report(ExposureResult.DOUBTFUL)
                forceOff(startInFlight = true)
            }
            return false
        }
        if (wasOn) {
            _state.update { it.copy(phase = Phase.Unknown, output = true, checkPaper = true) }
            report(ExposureResult.DOUBTFUL)
            forceOff(startInFlight = false)
            return false
        }
        return true
    }

    private suspend fun playCues(targetSeconds: Double, startedAt: Long) {
        cue(Cue.START)
        val endMs = (targetSeconds * 1000).toLong()
        var beat = 1000L
        while (beat < endMs - 100) {
            delayUntil(startedAt + beat)
            cue(Cue.TICK)
            beat += 1000
        }
        delayUntil(startedAt + endMs)
        cue(Cue.END)
    }

    /** Side checks. They never abort the exposure. Returns true if the plug runs no timer. */
    private suspend fun watchExposure(sentSeconds: Double, startedAt: Long): Boolean {
        var timerMissing = false
        if (sentSeconds >= STATUS_CHECK_MIN_SECONDS) {
            delayUntil(startedAt + 500)
            readDuringExposure()?.let { status ->
                val echoed = status.timerDuration
                when {
                    !status.output -> {
                        _state.update { it.copy(checkPaper = true, output = false) }
                    }
                    echoed == null -> {
                        timerMissing = true
                        _state.update { it.copy(checkPaper = true) }
                        notice("PLUG TIMER NOT RUNNING")
                    }
                    abs(echoed - sentSeconds) > ECHO_TOLERANCE_SECONDS -> {
                        _state.update { it.copy(checkPaper = true) }
                        notice("PLUG TIMER SET TO ${ExposureTiming.formatSeconds(echoed)} s")
                    }
                }
            }
        }
        if (sentSeconds >= BULB_CHECK_MIN_SECONDS) {
            delayUntil(startedAt + 2000)
            val status = readDuringExposure()
            val watts = status?.apower
            if (status?.output == true && watts != null && watts < BULB_MIN_WATTS) {
                _state.update { it.copy(bulbCheck = true) }
            }
        }
        delayUntil(startedAt + (sentSeconds * 1000).toLong())
        return timerMissing
    }

    private suspend fun readDuringExposure() = try {
        client.status().also { _state.update { s -> s.copy(link = PlugLink.OK) } }
    } catch (e: PlugException) {
        linkLost(e)
        null
    }

    private suspend fun verifyEnd(plugTimerMissing: Boolean) {
        if (!plugTimerMissing) {
            delay(250)
            if (awaitOutput()) {
                delay(500)
                if (awaitOutput()) {
                    _state.update { it.copy(checkPaper = true) }
                    report(ExposureResult.DOUBTFUL)
                    forceOff(startInFlight = false)
                    return
                }
            }
            finishOff()
            val trusted = !_state.value.checkPaper
            report(if (trusted) ExposureResult.COMPLETED else ExposureResult.DOUBTFUL)
        } else {
            report(ExposureResult.DOUBTFUL)
            forceOff(startInFlight = false)
        }
    }

    /** Reads the relay, holding VERIFY PLUG for as long as the plug does not answer. */
    private suspend fun awaitOutput(): Boolean {
        while (true) {
            try {
                val output = client.status().output
                _state.update {
                    it.copy(output = output, verifyPlug = false, link = PlugLink.OK)
                }
                return output
            } catch (e: PlugException) {
                linkLost(e)
                _state.update { it.copy(verifyPlug = true) }
                delay(1000)
            }
        }
    }

    // endregion
    // region FOCUS

    fun toggleFocus(timeoutSeconds: Int) {
        val s = _state.value
        when {
            s.phase == Phase.Focus || s.phase is Phase.FocusStarting -> stop()
            s.phase != Phase.Idle -> Unit
            s.output == true -> stop()
            s.offPending -> notice(s.leftStatus)
            s.link != PlugLink.OK -> notice(s.leftStatus)
            else -> {
                idleCall?.cancel()
                setPhase(Phase.FocusStarting(sent = false))
                action = scope.launch { startFocus(timeoutSeconds) }
            }
        }
    }

    private suspend fun startFocus(timeoutSeconds: Int) = commands.withLock {
        if (!confirmedOff()) return@withLock
        setPhase(Phase.FocusStarting(sent = true))
        try {
            client.switchOn(timeoutSeconds.toDouble())
            _state.update { it.copy(
                    phase = Phase.Focus, output = true,
                    focusEndsAtMs = clock() + timeoutSeconds * 1000L,
                ) }
        } catch (e: PlugException) {
            notice("FOCUS FAILED")
            if (e.error == PlugError.NOT_SENT || e.error == PlugError.AUTH) {
                linkLost(e)
                setPhase(Phase.Idle)
            } else {
                _state.update { it.copy(phase = Phase.Unknown, output = null) }
                forceOff(startInFlight = true)
            }
        }
    }

    // endregion
    // region STOP

    /**
     * Absolute priority: takes no lock and cancels whatever is running or in flight.
     * Also serves as the emergency OFF: pressing it again retries at once.
     */
    fun stop() {
        val before = phase
        if (before == Phase.Stopping) return
        if (before == Phase.StopFailed) {
            // Hammering the button must not cut off every attempt before its answer.
            if (clock() - offSentAt >= OFF_PAUSE_MS) retryOff()
            return
        }
        if (before == Phase.Idle && _state.value.output != true) return
        action?.cancel()
        idleCall?.cancel()
        stopJob?.cancel()
        report(ExposureResult.STOPPED)
        if (before is Phase.CountIn) {
            // The lamp was never switched on.
            setPhase(Phase.Idle)
            return
        }
        val startInFlight = before == Phase.Unknown ||
            (before is Phase.Starting && before.sent) ||
            (before is Phase.FocusStarting && before.sent)
        if (before is Phase.Starting && before.sent) {
            _state.update { it.copy(checkPaper = true) }
        }
        setPhase(Phase.Stopping)
        stopJob = scope.launch { forceOff(startInFlight) }
    }

    /**
     * Sends OFF at once instead of waiting for the next attempt. For the return of the app or of
     * Wi-Fi; does nothing unless a STOP is still unconfirmed.
     */
    fun retryOff() {
        if (phase != Phase.StopFailed && !offPending) return
        action?.cancel()
        stopJob?.cancel()
        stopJob = scope.launch { keepSendingOff() }
    }

    /**
     * The user sees that the lamp is dark: leaves STOP FAILED, but keeps sending OFF. Nothing can
     * be exposed until the plug confirms it.
     */
    fun lightIsOff() {
        if (phase != Phase.StopFailed) return
        _state.update { it.copy(phase = Phase.Idle, offPending = true) }
        onStopFailure(offAttempts - 1, StopOutcome.LEFT)
        retryOff()
    }

    /** Sends OFF until it is confirmed, then returns to idle. */
    private suspend fun forceOff(startInFlight: Boolean) {
        lateStart = startInFlight
        offAttempts = 0
        val confirmed = withTimeoutOrNull(STOP_BUDGET_MS) {
            for (attempt in 0 until STOP_ATTEMPTS) {
                if (attempt > 0) delay(STOP_RETRY_MS)
                if (offOnce(urgent = true)) return@withTimeoutOrNull true
            }
            false
        } ?: false
        if (confirmed) {
            settleLateStart()
            finishOff()
        } else {
            _state.update {
                it.copy(phase = Phase.StopFailed, output = null, link = PlugLink.OFFLINE)
            }
            needsConnect = true
            onStopFailure(offAttempts - 1, StopOutcome.OPEN)
            keepSendingOff()
        }
    }

    /** After STOP FAILED, on its screen or behind it. Patient: weak Wi-Fi needs longer timeouts. */
    private suspend fun keepSendingOff() {
        while (!offOnce(urgent = false)) delay(OFF_PAUSE_MS)
        settleLateStart()
        onStopFailure(
            offAttempts - 1, if (offPending) StopOutcome.LEFT_CONFIRMED else StopOutcome.CONFIRMED,
        )
        finishOff()
        notice("ENLARGER OFF CONFIRMED")
    }

    private suspend fun settleLateStart() {
        if (!lateStart) return
        delay(LATE_START_MS)
        while (!offConfirmedOrResent()) delay(STOP_RETRY_MS)
        lateStart = false
    }

    /** True once the plug reports the lamp off, even when the answer to OFF itself got lost. */
    private suspend fun offOnce(urgent: Boolean): Boolean {
        offAttempts++
        offSentAt = clock()
        try {
            client.switchOff(urgent)
        } catch (_: PlugException) {
            // The command may have arrived anyway: the status decides.
        }
        return try {
            !client.status(urgent).output
        } catch (_: PlugException) {
            false
        }
    }

    private suspend fun offConfirmedOrResent(): Boolean = try {
        !client.status(urgent = true).output || offOnce(urgent = true)
    } catch (_: PlugException) {
        _state.update { it.copy(verifyPlug = true) }
        offOnce(urgent = true)
    }

    private fun finishOff() {
        _state.update {
            it.copy(
                offPending = false,
                phase = Phase.Idle,
                output = false,
                verifyPlug = false,
                link = if (needsConnect) PlugLink.CONNECTING else PlugLink.OK,
            )
        }
        if (needsConnect && pollLoop != null) startPolling()
    }

    // endregion

    fun acknowledgePaper() {
        _state.update { it.copy(checkPaper = false) }
    }

    fun dismissNotice(id: Long) {
        _state.update { if (it.notice?.id == id) it.copy(notice = null) else it }
    }

    private fun notice(text: String) {
        noticeId += 1
        _state.update { it.copy(notice = Notice(noticeId, text)) }
    }

    private fun report(result: ExposureResult) {
        val listener = resultListener
        resultListener = null
        listener?.invoke(result)
    }

    private fun setPhase(phase: Phase) = _state.update { it.copy(phase = phase) }

    private suspend fun delayUntil(timeMs: Long) {
        val wait = timeMs - clock()
        if (wait > 0) delay(wait)
    }

    private companion object {
        const val POLL_INTERVAL_MS = 3000L
        const val COUNT_IN_BEATS = 4
        const val STATUS_CHECK_MIN_SECONDS = 1.5
        const val BULB_CHECK_MIN_SECONDS = 4.0
        const val BULB_MIN_WATTS = 50.0
        const val ECHO_TOLERANCE_SECONDS = 0.05
        const val STOP_ATTEMPTS = 3
        const val STOP_RETRY_MS = 150L
        const val STOP_BUDGET_MS = 2900L
        const val LATE_START_MS = 400L
        const val OFF_PAUSE_MS = 1000L
    }
}
