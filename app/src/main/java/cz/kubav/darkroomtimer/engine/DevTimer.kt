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
    val startedAtMs: Long = 0,
    /** Idle again, but the last run reached its end and nobody has reacted yet. */
    val finished: Boolean = false,
) {
    val running get() = totalSeconds != null

    fun elapsedMs(nowMs: Long): Long =
        (nowMs - startedAtMs).coerceIn(0, (totalSeconds ?: 0) * 1000L)
}

/**
 * Paper development, without a pause. Independent of the plug and of the screen that is open.
 * Signals every 30 seconds, differently at whole minutes, and at the end.
 */
class DevTimer(
    private val scope: CoroutineScope,
    private val clock: () -> Long,
    private val cue: (Cue) -> Unit,
) {
    private val _state = MutableStateFlow(DevState())
    val state: StateFlow<DevState> = _state.asStateFlow()
    private var job: Job? = null

    fun play(totalSeconds: Int) {
        if (_state.value.running) return
        val startedAt = clock()
        _state.value = DevState(totalSeconds, startedAt)
        job = scope.launch { run(totalSeconds * 1000L, startedAt) }
    }

    /** Also clears a finished run. */
    fun stop() {
        job?.cancel()
        _state.value = DevState()
    }

    private suspend fun run(total: Long, startedAt: Long) {
        var mark = MARK_MS
        while (mark < total) {
            delayUntil(startedAt + mark)
            // A mark missed while the phone slept is skipped, not played late.
            if (clock() - startedAt - mark < MARK_MS / 2) {
                cue(if (mark % (2 * MARK_MS) == 0L) Cue.DEV_MINUTE else Cue.DEV_HALF)
            }
            mark += MARK_MS
        }
        delayUntil(startedAt + total)
        _state.value = DevState(finished = true)
        cue(Cue.DEV_END)
    }

    private suspend fun delayUntil(timeMs: Long) {
        val wait = timeMs - clock()
        if (wait > 0) delay(wait)
    }

    private companion object {
        const val MARK_MS = 30_000L
    }
}
