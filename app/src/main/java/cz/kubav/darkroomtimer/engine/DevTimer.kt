package cz.kubav.darkroomtimer.engine

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class DevState(
    /** The running time, frozen at PLAY; null when idle. */
    val totalSeconds: Int? = null,
    /** Start of the first round. */
    val startedAtMs: Long = 0,
    /** Rounds completed by REPEAT since [startedAtMs]. */
    val roundsDone: Int = 0,
    /** Idle again, but the last run reached its end and nobody has reacted yet. */
    val finished: Boolean = false,
    /** Idle again, stopped by hand after this long, all rounds together. */
    val stoppedAfterMs: Long? = null,
) {
    val running get() = totalSeconds != null
    private val roundMs get() = (totalSeconds ?: 0) * 1000L

    /** Within the current round. */
    fun elapsedMs(nowMs: Long): Long =
        (nowMs - startedAtMs - roundsDone * roundMs).coerceIn(0, roundMs)

    /** All rounds together. */
    fun totalElapsedMs(nowMs: Long): Long = roundsDone * roundMs + elapsedMs(nowMs)
}

/**
 * Paper development, without a pause. Independent of the plug and of the screen that is open.
 * Signals every 30 seconds, differently at whole minutes, at the end of
 * every round that continues, and at the real end.
 */
class DevTimer(
    private val scope: CoroutineScope,
    private val clock: () -> Long,
    private val cue: (Cue) -> Unit,
    /** Asked at the end of every round, so it can be switched while the time runs. */
    private val repeat: () -> Boolean = { false },
) {
    private val _state = MutableStateFlow(DevState())
    val state: StateFlow<DevState> = _state.asStateFlow()
    private var job: Job? = null
    private var changedAt: Long? = null

    /**
     * The one button: starts, or stops at once. Ignored shortly after every start, stop and end,
     * so a double tap or a STOP that comes a moment late cannot undo it.
     */
    fun press(totalSeconds: Int) {
        val last = changedAt
        if (last != null && clock() - last < GUARD_MS) return
        if (_state.value.running) stop() else play(totalSeconds)
    }

    fun play(totalSeconds: Int) {
        if (_state.value.running) return
        val startedAt = clock()
        changedAt = startedAt
        _state.value = DevState(totalSeconds, startedAt)
        job = scope.launch { run(totalSeconds * 1000L, startedAt) }
    }

    fun stop() {
        val s = _state.value
        if (!s.running) return
        job?.cancel()
        changedAt = clock()
        _state.value = DevState(stoppedAfterMs = s.totalElapsedMs(clock()))
    }

    /** Forgets how the last run ended. */
    fun clear() {
        if (!_state.value.running) _state.value = DevState()
    }

    private suspend fun run(total: Long, startedAt: Long) {
        while (true) {
            // Always counted from the first start, so small delays do not add up.
            val roundStart = startedAt + _state.value.roundsDone * total
            playMarks(total, roundStart)
            val end = roundStart + total
            delayUntil(end)
            if (!repeat()) break
            // More than one round may have passed while the phone slept.
            val done = ((clock() - startedAt) / total).toInt()
            _state.value = _state.value.copy(roundsDone = done)
            if (clock() - end < MARK_MS / 2) cue(Cue.DEV_ROUND)
        }
        changedAt = clock()
        _state.value = DevState(finished = true)
        cue(Cue.DEV_END)
    }

    private suspend fun playMarks(total: Long, roundStart: Long) {
        var mark = MARK_MS
        while (mark < total) {
            delayUntil(roundStart + mark)
            // A mark missed while the phone slept is skipped, not played late.
            if (clock() - roundStart - mark < MARK_MS / 2) {
                cue(if (mark % (2 * MARK_MS) == 0L) Cue.DEV_MINUTE else Cue.DEV_HALF)
            }
            mark += MARK_MS
        }
    }

    private suspend fun delayUntil(timeMs: Long) {
        val wait = timeMs - clock()
        if (wait > 0) delay(wait)
    }

    companion object {
        const val GUARD_MS = 600L
        private const val MARK_MS = 30_000L
    }
}
