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
        var repeat = false
        val timer = DevTimer(
            test.backgroundScope, { test.currentTime }, { cues += it to test.currentTime / 1000 }, { repeat },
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
    }

    @Test
    fun oddTimeEndsBetweenMarks() = rig {
        timer.play(75)
        pass(80_000)
        assertEquals(listOf(30L, 60L, 75L), cues.map { it.second })
        assertEquals(Cue.DEV_END, cues.last().first)
    }

    @Test
    fun shortTimeHasOnlyTheEndSignal() = rig {
        timer.play(5)
        pass(6_000)
        assertEquals(listOf(Cue.DEV_END to 5L), cues)
    }

    @Test
    fun oneSecondRepeatsWithoutDrift() = rig {
        repeat = true
        timer.play(1)
        pass(3_500)
        assertEquals(listOf(Cue.DEV_ROUND to 1L, Cue.DEV_ROUND to 2L, Cue.DEV_ROUND to 3L), cues)
        assertEquals(500, elapsed)
        repeat = false
        pass(1_000)
        assertEquals(Cue.DEV_END to 4L, cues.last())
    }

    @Test
    fun anHourEndsAfterAnHour() = rig {
        timer.play(3600)
        pass(3_600_000)
        assertEquals(Cue.DEV_END to 3600L, cues.last())
        assertEquals(120, cues.size)
    }

    @Test
    fun stepsStayInRangeAndOnRoundTimes() {
        assertEquals(5, ClockTime.step(1, 1, 5))
        assertEquals(10, ClockTime.step(5, 1, 5))
        assertEquals(85, ClockTime.step(75, 1, 10))
        assertEquals(1, ClockTime.step(5, -1, 5))
        assertEquals(1, ClockTime.step(1, -1, 1))
        assertEquals(3600, ClockTime.step(3590, 1, 30))
    }

    @Test
    fun pressingPlayAgainChangesNothing() = rig {
        timer.play(60)
        pass(20_000)
        timer.play(300)
        assertEquals(20_000, elapsed)
        pass(40_000)
        assertEquals(Cue.DEV_END, cues.last().first)
        assertEquals(60L, cues.last().second)
    }

    @Test
    fun stopResetsAndSilences() = rig {
        timer.play(60)
        pass(10_000)
        timer.stop()
        pass(100_000)
        assertFalse(state.running)
        assertFalse(state.finished)
        assertTrue(cues.isEmpty())
        timer.play(30)
        pass(30_000)
        assertTrue(state.finished)
        timer.play(60)
        assertFalse(state.finished)
        assertEquals(60, state.totalSeconds)
        assertEquals(0, elapsed)
    }

    @Test
    fun typedTimes() {
        assertEquals(90, ClockTime.parse("130"))
        assertEquals(90, ClockTime.parse("90"))
        assertEquals(600, ClockTime.parse("1000"))
        assertEquals(3600, ClockTime.parse("6000"))
        assertEquals(1, ClockTime.parse("1"))
        assertEquals(5, ClockTime.parse("05"))
        assertEquals(30, ClockTime.parse("30"))
        for (bad in listOf("", "0", "00", "175", "6001", "9999")) assertNull(bad, ClockTime.parse(bad))
        assertEquals("0:05", ClockTime.typed("5"))
        assertEquals("12:34", ClockTime.typed("1234"))
        assertEquals("1:05", ClockTime.format(65))
    }

    @Test
    fun oneTapStopsAndRemembersTheElapsedTime() = rig {
        timer.press(120)
        pass(84_300)
        assertTrue(state.running)
        timer.press(120)
        assertFalse(state.running)
        assertEquals(84_300L, state.stoppedAfterMs)
        pass(5000)
        assertEquals(84_300L, state.stoppedAfterMs)
        timer.press(120)
        assertTrue(state.running)
        assertNull(state.stoppedAfterMs)
    }

    @Test
    fun doubleTapCountsAsOneTap() = rig {
        timer.press(60)
        pass(300)
        timer.press(60)
        assertTrue(state.running)
        pass(299)
        timer.press(60)
        assertTrue(state.running)
        pass(1)
        timer.press(60)
        assertFalse(state.running)
        pass(300)
        timer.press(60)
        assertFalse(state.running)
        pass(300)
        timer.press(60)
        assertTrue(state.running)
    }

    @Test
    fun stopJustAfterTheEndDoesNotStartAgain() = rig {
        timer.press(30)
        pass(30_200)
        timer.press(30)
        assertTrue(state.finished)
        pass(600)
        timer.press(30)
        assertTrue(state.running)
    }

    @Test
    fun clearForgetsTheEndButNeverStops() = rig {
        timer.press(60)
        pass(1000)
        timer.clear()
        assertTrue(state.running)
        timer.stop()
        timer.clear()
        assertNull(state.stoppedAfterMs)
    }

    @Test
    fun twelveRoundsStayOnTheOriginalStart() = rig {
        repeat = true
        timer.press(60)
        pass(12 * 60_000L + 24_000)
        assertEquals(12, state.roundsDone)
        assertEquals(24_000, elapsed)
        assertEquals(12 * 60_000L + 24_000, state.totalElapsedMs(12 * 60_000L + 24_000))
        val expected = (0 until 12).flatMap {
            listOf(Cue.DEV_HALF to it * 60L + 30, Cue.DEV_ROUND to it * 60L + 60)
        }
        assertEquals(expected, cues)
        timer.press(60)
        assertEquals(12 * 60_000L + 24_000, state.stoppedAfterMs)
        pass(120_000)
        assertEquals(expected, cues)
    }

    @Test
    fun repeatSwitchedOffEndsAfterTheCurrentRound() = rig {
        repeat = true
        timer.press(90)
        pass(200_000)
        assertEquals(2, state.roundsDone)
        repeat = false
        pass(69_000)
        assertTrue(state.running)
        pass(1000)
        assertTrue(state.finished)
        pass(200_000)
        assertEquals(
            listOf(Cue.DEV_ROUND to 90L, Cue.DEV_ROUND to 180L, Cue.DEV_END to 270L),
            cues.filter { it.first == Cue.DEV_ROUND || it.first == Cue.DEV_END },
        )
        // A round that ends on a minute or half-minute gives only its own signal.
        assertEquals(cues.size, cues.map { it.second }.toSet().size)
    }

    @Test
    fun lateWakeUpsDoNotAddUpAndMissedRoundsAreCounted() = runTest {
        // Every wait ends 400 ms late, and once the phone sleeps through more than two rounds.
        var slept = 0L
        val ends = mutableListOf<Long>()
        val now = { currentTime + slept }
        val timer = DevTimer(backgroundScope, { now() / 400 * 400 }, { if (it == Cue.DEV_ROUND) ends += now() }) { true }
        timer.press(70)
        advanceTimeBy(10 * 70_000L + 1000)
        runCurrent()
        assertEquals(10, ends.size)
        ends.forEachIndexed { i, at -> assertTrue("$at", at - (i + 1) * 70_000L in 0..400) }
        slept = 150_000
        advanceTimeBy(70_000)
        runCurrent()
        assertEquals(13, timer.state.value.roundsDone)
        assertEquals(now() / 400 * 400, timer.state.value.totalElapsedMs(now() / 400 * 400))
    }
}
