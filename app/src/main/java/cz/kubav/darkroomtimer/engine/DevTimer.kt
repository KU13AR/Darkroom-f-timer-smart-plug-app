package cz.kubav.darkroomtimer.engine

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class DevState(
    /** Null until PLAY is pressed. */
    val totalSeconds: Int? = null,
    val runningSinceMs: Long? = null,
    /** Time counted before the last pause. */
    val countedMs: Long = 0,
    val finished: Boolean = false,
) {
    val running get() = runningSinceMs != null
    val idle get() = totalSeconds == null

    fun elapsedMs(nowMs: Long): Long {
        val running = runningSinceMs?.let { (nowMs - it).coerceAtLeast(0) } ?: 0
        return (countedMs + running).coerceAtMost((totalSeconds ?: 0) * 1000L)
    }
}

/**
 * Paper development. Independent of the plug and of the screen that is open. Signals every
 * 30 seconds, differently at whole minutes, and at the end.
 */
class DevTimer(
    private val scope: CoroutineScope,
    private val clock: () -> Long,
    private val cue: (Cue) -> Unit,
) {
    private val _state = MutableStateFlow(DevState())
    val state: StateFlow<DevState> = _state.asStateFlow()
    private var job: Job? = null

    /** Starts [totalSeconds], continues after a pause, or starts again after the end. */
    fun play(totalSeconds: Int) {
        val s = _state.value
        if (s.running) return
        val from = if (s.idle || s.finished) DevState(totalSeconds) else s
        _state.value = from.copy(runningSinceMs = clock())
        job = scope.launch { run(from.totalSeconds ?: totalSeconds, from.countedMs) }
    }

    fun pause() {
        val s = _state.value
        if (!s.running) return
        job?.cancel()
        _state.value = s.copy(runningSinceMs = null, countedMs = s.elapsedMs(clock()))
    }

    fun stop() {
        job?.cancel()
        _state.value = DevState()
    }

    private suspend fun run(totalSeconds: Int, countedMs: Long) {
        val total = totalSeconds * 1000L
        val startedAt = clock() - countedMs
        var mark = (countedMs / MARK_MS + 1) * MARK_MS
        while (mark < total) {
            delayUntil(startedAt + mark)
            // A mark missed while the phone slept is skipped, not played late.
            if (clock() - startedAt - mark < MARK_MS / 2) {
                cue(if (mark % (2 * MARK_MS) == 0L) Cue.DEV_MINUTE else Cue.DEV_HALF)
            }
            mark += MARK_MS
        }
        delayUntil(startedAt + total)
        _state.value = DevState(totalSeconds, countedMs = total, finished = true)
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
