package cz.kubav.darkroomtimer.engine

import cz.kubav.darkroomtimer.core.StripSetup
import cz.kubav.darkroomtimer.core.StripTest
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Walks through a test strip. Only a confirmed exposure advances it; STOP or any doubt ends the
 * test, because the paper can no longer be trusted. MANUAL waits for [fireNext] before every
 * strip; AUTO waits only for the first one and then for the dark gap.
 */
class StripSequencer(
    private val enlarger: EnlargerController,
    private val scope: CoroutineScope,
    private val clock: () -> Long,
    private val cue: (Cue) -> Unit,
) {
    private val _test = MutableStateFlow<StripTest?>(null)
    private val _gapEndsAtMs = MutableStateFlow<Long?>(null)
    private var gapJob: Job? = null
    private var relayOffsetMs = 0
    private var foreground = true
    private var endedAtMs: Long? = null

    /** Null until the first strip of a test is fired. */
    val test: StateFlow<StripTest?> = _test.asStateFlow()

    /** Set while AUTO keeps the lamp dark before the next strip. */
    val gapEndsAtMs: StateFlow<Long?> = _gapEndsAtMs.asStateFlow()

    fun restore(saved: StripTest?) {
        if (_test.value == null) _test.value = saved
    }

    /** Fires the next strip or starts a new test. Returns why it cannot, or null. */
    fun fireNext(
        baseSeconds: Double,
        setup: StripSetup,
        relayOffsetMs: Int,
        countIn: Boolean,
    ): String? {
        val current = _test.value
        if (current != null && !current.running || gapJob != null) return null
        val test = current ?: StripTest(baseSeconds, setup)
        if (current == null) {
            StripTest.problem(baseSeconds, setup, relayOffsetMs)?.let { return it }
        }
        this.relayOffsetMs = relayOffsetMs
        fire(test, countIn)
        return null
    }

    /** When the plug refuses, the test stays where it is and waits for START. */
    private fun fire(test: StripTest, countIn: Boolean) {
        val seconds = test.rows[test.fired].firingSeconds
        val started = enlarger.start(seconds, relayOffsetMs, countIn) { onResult(it) }
        if (started) _test.value = test
    }

    private fun onResult(result: ExposureResult) {
        // After stop() the result is already known.
        val test = _test.value?.takeIf { it.running } ?: return
        val next = when (result) {
            ExposureResult.COMPLETED -> test.copy(fired = test.fired + 1)
            // Nothing reached the paper: the same strip can be fired again.
            ExposureResult.NOT_STARTED -> test.takeIf { it.fired > 0 }
            ExposureResult.STOPPED, ExposureResult.DOUBTFUL -> ended(test)
        }
        _test.value = next
        val goOn = result == ExposureResult.COMPLETED && next?.running == true
        if (goOn && next.setup.auto && foreground) startGap(next.setup.gapSeconds)
    }

    /** The gap starts only after the plug has confirmed that the lamp is off. */
    private fun startGap(seconds: Int) {
        val endsAt = clock() + seconds * 1000L
        _gapEndsAtMs.value = endsAt
        gapJob = scope.launch {
            for (beat in minOf(BEEPS, seconds) downTo 1) {
                delayUntil(endsAt - beat * 1000L)
                cue(Cue.COUNT_IN)
            }
            delayUntil(endsAt)
            gapJob = null
            _gapEndsAtMs.value = null
            _test.value?.takeIf { it.running }?.let { fire(it, countIn = false) }
        }
    }

    private fun cancelGap() {
        gapJob?.cancel()
        gapJob = null
        _gapEndsAtMs.value = null
    }

    /** AUTO never lights the lamp behind another app: the next strip then waits for START. */
    fun setForeground(active: Boolean) {
        foreground = active
        if (!active) cancelGap()
    }

    /**
     * STOP, the same for MANUAL and AUTO, during an exposure and in the dark gap: nothing more is
     * fired, the lamp goes off and the test waits for [clear]. Sends no OFF when the plug has
     * already confirmed that the lamp is off.
     */
    fun stop() {
        end()
        enlarger.stop()
    }

    /** Ends a running test between two strips. */
    fun end() {
        cancelGap()
        _test.value = _test.value?.let { if (it.running) ended(it) else it }
    }

    /** Stays on screen even without a finished strip, so STOP always leads to the same place. */
    private fun ended(test: StripTest): StripTest {
        endedAtMs = clock()
        return test.copy(stopped = true)
    }

    /**
     * Drops the results, ready for a new test. NEW takes the place of END, so it is ignored
     * shortly after a test was ended: a double tap must not press both.
     */
    fun clear(): Boolean {
        val ended = endedAtMs
        if (_test.value?.running == true || ended != null && clock() - ended < GUARD_MS) return false
        _test.value = null
        return true
    }

    private suspend fun delayUntil(timeMs: Long) {
        val wait = timeMs - clock()
        if (wait > 0) delay(wait)
    }

    companion object {
        const val GUARD_MS = 600L
        private const val BEEPS = 3
    }
}
