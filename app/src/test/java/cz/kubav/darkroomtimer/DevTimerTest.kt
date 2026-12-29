package cz.kubav.darkroomtimer

import cz.kubav.darkroomtimer.core.ClockTime
import cz.kubav.darkroomtimer.engine.Cue
import cz.kubav.darkroomtimer.engine.DevTimer
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DevTimerTest {
    private class Rig(private val test: TestScope) {
        val cues = mutableListOf<Pair<Cue, Long>>()
        val timer = DevTimer(
            test.backgroundScope, { test.currentTime }, { cues += it to test.currentTime / 1000 },
        )
        val state get() = timer.state.value
        val elapsed get() = state.elapsedMs(test.currentTime)

        fun pass(ms: Long) {
            test.advanceTimeBy(ms)
            test.runCurrent()
        }
    }

    private fun rig(block: Rig.() -> Unit) = runTest { Rig(this).block() }

    @Test
    fun signalsHalvesMinutesAndTheEnd() = rig {
        timer.play(120)
        pass(130_000)
        assertEquals(
            listOf(Cue.DEV_HALF to 30L, Cue.DEV_MINUTE to 60L, Cue.DEV_HALF to 90L, Cue.DEV_END to 120L),
            cues,
        )
        assertTrue(state.finished)
        assertFalse(state.running)
        assertEquals(120_000, elapsed)
    }

    @Test
    fun oddTimeEndsBetweenMarks() = rig {
        timer.play(75)
        pass(80_000)
        assertEquals(listOf(30L, 60L, 75L), cues.map { it.second })
        assertEquals(Cue.DEV_END, cues.last().first)
    }

    @Test
    fun pauseHoldsTheTimeAndItsSignals() = rig {
        timer.play(60)
        pass(20_000)
        timer.pause()
        pass(100_000)
        assertEquals(20_000, elapsed)
        assertTrue(cues.isEmpty())
        // A changed setting must not alter a paused run.
        timer.play(300)
        pass(10_000)
        assertEquals(listOf(Cue.DEV_HALF), cues.map { it.first })
        pass(30_000)
        assertEquals(Cue.DEV_END, cues.last().first)
        assertEquals(60, state.totalSeconds)
    }

    @Test
    fun pauseExactlyOnAMarkDoesNotRepeatIt() = rig {
        timer.play(60)
        pass(30_000)
        timer.pause()
        timer.play(60)
        pass(1000)
        assertEquals(1, cues.size)
    }

    @Test
    fun stopResetsAndSilences() = rig {
        timer.play(60)
        pass(10_000)
        timer.stop()
        pass(100_000)
        assertTrue(state.idle)
        assertTrue(cues.isEmpty())
        timer.play(30)
        pass(30_000)
        assertTrue(state.finished)
        timer.play(60)
        assertEquals(60, state.totalSeconds)
        assertEquals(0, elapsed)
    }

    @Test
    fun typedTimes() {
        assertEquals(90, ClockTime.parse("130"))
        assertEquals(90, ClockTime.parse("90"))
        assertEquals(600, ClockTime.parse("1000"))
        assertEquals(30, ClockTime.parse("30"))
        for (bad in listOf("", "29", "175", "1001", "5", "00")) assertNull(bad, ClockTime.parse(bad))
        assertEquals("0:05", ClockTime.typed("5"))
        assertEquals("12:34", ClockTime.typed("1234"))
        assertEquals("1:05", ClockTime.format(65))
    }
}
