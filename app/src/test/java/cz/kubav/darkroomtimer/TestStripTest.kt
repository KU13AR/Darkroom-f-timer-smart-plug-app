package cz.kubav.darkroomtimer

import cz.kubav.darkroomtimer.core.ExposureTiming
import cz.kubav.darkroomtimer.core.StopStep
import cz.kubav.darkroomtimer.core.StripAnchor
import cz.kubav.darkroomtimer.core.StripMode
import cz.kubav.darkroomtimer.core.StripSetup
import cz.kubav.darkroomtimer.core.StripTest
import cz.kubav.darkroomtimer.engine.Cue
import cz.kubav.darkroomtimer.engine.EnlargerController
import cz.kubav.darkroomtimer.engine.Phase
import cz.kubav.darkroomtimer.engine.StripSequencer
import cz.kubav.darkroomtimer.plug.FakeEnlargerPlugClient
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class TestStripTest {
    private val default = StripSetup()

    private fun shown(values: List<Double>) = values.map { ExposureTiming.formatSeconds(it) }

    @Test
    fun centeredCumulative() {
        val rows = StripTest.rows(10.0, default)
        assertEquals(listOf("−1", "−½", "0", "+½", "+1"), rows.map { it.label })
        assertEquals(listOf("5.0", "7.1", "10.0", "14.1", "20.0"), shown(rows.map { it.targetSeconds }))
        assertEquals(listOf("5.0", "2.1", "2.9", "4.1", "5.9"), shown(rows.map { it.firingSeconds }))
        assertEquals(20.0, rows.sumOf { it.firingSeconds }, 1e-9)
    }

    @Test
    fun upwardAndOtherCounts() {
        val up = StripTest.rows(10.0, default.copy(anchor = StripAnchor.UPWARD))
        assertEquals(listOf("0", "+½", "+1", "+1½", "+2"), up.map { it.label })
        val seven = StripTest.rows(10.0, default.copy(count = 7, step = StopStep.THIRD))
        assertEquals(listOf("−1", "−⅔", "−⅓", "0", "+⅓", "+⅔", "+1"), seven.map { it.label })
    }

    @Test
    fun twoAndTenStripsInAllModes() {
        for (count in listOf(2, 10)) for (linear in listOf(false, true)) {
            for (anchor in StripAnchor.entries) {
                val setup = default.copy(count = count, linear = linear, linearStep = 1.0, anchor = anchor)
                val rows = StripTest.rows(10.0, setup)
                assertEquals(count, rows.size)
                assertEquals(10.0, rows[setup.baseStrip(10.0) - 1].targetSeconds, 1e-9)
                assertEquals("0", rows[setup.baseStrip(10.0) - 1].label)
                assertEquals(rows.last().targetSeconds, StripTest.longest(10.0, setup), 1e-9)
                // CUMULATIVE adds up to the longest strip, SEPARATE gives every strip its own time.
                assertEquals(rows.last().targetSeconds, rows.sumOf { it.firingSeconds }, 1e-9)
                val separate = StripTest.rows(10.0, setup.copy(mode = StripMode.SEPARATE))
                assertEquals(rows.map { it.targetSeconds }, separate.map { it.firingSeconds })
                assertNull(StripTest.problem(10.0, setup, 0))
            }
        }
        assertEquals(1, default.copy(count = 2).baseStrip(10.0) - 1)
        val ten = StripTest.rows(10.0, default.copy(count = 10))
        assertEquals(listOf("−2½", "−2", "−1½", "−1", "−½", "0", "+½", "+1", "+1½", "+2"), ten.map { it.label })
        assertEquals("1.8", ExposureTiming.formatSeconds(ten.first().targetSeconds))
        assertEquals("40.0", ExposureTiming.formatSeconds(ten.last().targetSeconds))
        val seconds = StripTest.rows(10.0, default.copy(count = 10, linear = true, linearStep = 1.0))
        assertEquals(listOf(5.0, 14.0), listOf(seconds.first(), seconds.last()).map { it.targetSeconds })
    }

    @Test
    fun tenStripsBeyondTheLimitsAreRefused() {
        val ten = default.copy(count = 10)
        assertEquals("STRIP 1: TOO SHORT · MIN 0.30 s", StripTest.problem(1.0, ten, 0))
        val stops = ten.copy(step = StopStep.FULL, anchor = StripAnchor.UPWARD)
        assertEquals("STRIP 8: TOO LONG · MAX 900.0 s", StripTest.problem(10.0, stops, 0))
        assertEquals(5120.0, StripTest.longest(10.0, stops), 1e-6)
    }

    @Test
    fun separateFiresFullTargets() {
        val rows = StripTest.rows(10.0, default.copy(mode = StripMode.SEPARATE))
        rows.forEach { assertEquals(it.targetSeconds, it.firingSeconds, 0.0) }
    }

    @Test
    fun halfStopsFromTwoSecondsInBothModes() {
        val upward = StripSetup(anchor = StripAnchor.UPWARD)
        assertEquals("5 STRIPS, +½ STOP", upward.summary(2.0))
        val cumulative = StripTest.rows(2.0, upward)
        assertEquals(listOf("2.0", "2.8", "4.0", "5.7", "8.0"), shown(cumulative.map { it.targetSeconds }))
        assertEquals(8.0, cumulative.sumOf { it.firingSeconds }, 1e-9)
        val separate = StripTest.rows(2.0, upward.copy(mode = StripMode.SEPARATE))
        assertEquals(separate.map { it.targetSeconds }, separate.map { it.firingSeconds })
    }

    @Test
    fun linearStepsInBothModes() {
        val linear = StripSetup(anchor = StripAnchor.UPWARD, linear = true)
        assertEquals("5 STRIPS, +2 s", linear.summary(4.0))
        assertEquals(listOf(4.0, 2.0, 2.0, 2.0, 2.0), StripTest.rows(4.0, linear).map { it.firingSeconds })
        assertEquals(
            listOf(4.0, 6.0, 8.0, 10.0, 12.0),
            StripTest.rows(4.0, linear.copy(mode = StripMode.SEPARATE)).map { it.firingSeconds },
        )
    }

    @Test
    fun linearStripsAreSecondsApart() {
        val linear = default.copy(linear = true, linearStep = 2.0)
        val rows = StripTest.rows(10.0, linear)
        assertEquals(listOf("−4 s", "−2 s", "0", "+2 s", "+4 s"), rows.map { it.label })
        assertEquals(listOf(6.0, 8.0, 10.0, 12.0, 14.0), rows.map { it.targetSeconds })
        assertEquals(listOf(6.0, 2.0, 2.0, 2.0, 2.0), rows.map { it.firingSeconds })
        val fine = linear.copy(linearStep = 0.5, anchor = StripAnchor.UPWARD)
        assertEquals("+0.5 s", StripTest.rows(10.0, fine)[1].label)
        assertEquals("5 s apart", "5 s", linear.copy(linearStep = 5.0).stepLabel(10.0))
        assertEquals("½ STOP", default.stepLabel(10.0))
    }

    @Test
    fun linearStripsBelowZeroStartAtBaseInstead() {
        val linear = default.copy(linear = true, linearStep = 2.0)
        assertEquals(listOf(4.0, 6.0, 8.0, 10.0, 12.0), StripTest.rows(4.0, linear).map { it.targetSeconds })
        assertNull(StripTest.problem(4.0, linear, 0))
    }

    @Test
    fun stepBaseRepeatsTheSameExposure() {
        val setup = StripSetup(linear = true, stepIsBase = true)
        for (base in listOf(3.0, 4.0)) {
            val totals = List(5) { base * (it + 1) }
            val cumulative = StripTest.rows(base, setup)
            assertEquals(List(5) { base }, cumulative.map { it.firingSeconds })
            assertEquals(totals, cumulative.map { it.targetSeconds })
            val separate = StripTest.rows(base, setup.copy(mode = StripMode.SEPARATE))
            assertEquals(totals, separate.map { it.firingSeconds })
            assertEquals(totals, separate.map { it.targetSeconds })
            assertNull(StripTest.problem(base, setup, 0))
        }
    }

    @Test
    fun stepBaseFollowsTheBase() {
        val setup = StripSetup(linear = true, stepIsBase = true, linearStep = 7.0)
        assertEquals("5 STRIPS, +3 s", setup.summary(3.0))
        assertEquals("5 STRIPS, +4.5 s", setup.summary(4.5))
        assertEquals(15.0, StripTest.longest(3.0, setup), 1e-9)
        assertEquals(22.5, StripTest.longest(4.5, setup), 1e-9)
        // Stops ignore it.
        val stops = setup.copy(linear = false)
        assertEquals(StripTest.rows(3.0, default), StripTest.rows(3.0, stops))
        assertEquals("5 STRIPS, +½ STOP", stops.summary(3.0))
    }

    @Test
    fun customStepFromTheKeypad() {
        val setup = StripSetup(linear = true, linearStep = 4.0, anchor = StripAnchor.UPWARD)
        assertEquals("4 s", setup.stepLabel(3.0))
        assertEquals(listOf(3.0, 7.0, 11.0, 15.0, 19.0), StripTest.rows(3.0, setup).map { it.targetSeconds })
        assertEquals(listOf(3.0, 4.0, 4.0, 4.0, 4.0), StripTest.rows(3.0, setup).map { it.firingSeconds })
        val fine = setup.copy(linearStep = 0.3)
        assertEquals(listOf("0", "+0.3 s", "+0.6 s", "+0.9 s", "+1.2 s"), StripTest.rows(3.0, fine).map { it.label })
        assertNull(StripTest.problem(3.0, fine, 0))
    }

    @Test
    fun middleStripWhileTheTimesAllowIt() {
        val setup = StripSetup(linear = true, linearStep = 2.0)
        assertTrue(setup.middleFits(10.0))
        assertEquals(3, setup.baseStrip(10.0))
        assertEquals(listOf(6.0, 8.0, 10.0, 12.0, 14.0), StripTest.rows(10.0, setup).map { it.targetSeconds })
        // Exactly the minimum of 0.3 s still fits.
        assertTrue(setup.middleFits(4.3))
        assertFalse(setup.middleFits(4.29))
        assertTrue(StripSetup(count = 3, linear = true, linearStep = 0.3).middleFits(0.6))
        for (count in StripSetup.COUNTS) {
            assertFalse(setup.copy(count = count, stepIsBase = true).middleFits(600.0))
            assertTrue(setup.copy(count = count, linear = false).middleFits(0.3))
        }
    }

    @Test
    fun middleStripComesBackWhenItFitsAgain() {
        val setup = StripSetup(linear = true, linearStep = 2.0)
        assertFalse(setup.middleFits(3.0))
        assertEquals(1, setup.baseStrip(3.0))
        assertEquals(listOf(3.0, 5.0, 7.0, 9.0, 11.0), StripTest.rows(3.0, setup).map { it.targetSeconds })
        assertEquals("after a longer base", 3, setup.baseStrip(10.0))
        assertEquals("after a shorter step", 3, setup.copy(linearStep = 1.0).baseStrip(3.0))
        assertEquals("after fewer strips", 2, setup.copy(count = 3).baseStrip(3.0))
        assertEquals("after step BASE", 3, setup.copy(stepIsBase = true).copy(stepIsBase = false).baseStrip(10.0))
        val upward = setup.copy(anchor = StripAnchor.UPWARD)
        assertEquals("STRIP 1 stays chosen", 1, upward.baseStrip(10.0))
    }

    @Test
    fun storedStepsSurviveTheUpdate() {
        val fresh = StripSetup().withStoredStep(null, null)
        assertTrue(fresh.stepIsBase)
        val old = StripSetup().withStoredStep(5.0, null)
        assertFalse(old.stepIsBase)
        assertEquals(5.0, old.linearStep, 0.0)
        assertEquals(12.5, StripSetup().withStoredStep(12.5, false).linearStep, 0.0)
        assertTrue(StripSetup().withStoredStep(4.0, true).stepIsBase)
        assertEquals(2.0, StripSetup().withStoredStep(-1.0, false).linearStep, 0.0)
        // A test saved by an older version has no word about BASE.
        val saved = """{"baseSeconds":10.0,"setup":{"linear":true},"fired":5}"""
        assertEquals(14.0, StripTest.decode(saved)!!.rows.last().targetSeconds, 0.0)
        val base = StripTest(3.0, StripSetup(linear = true, stepIsBase = true), fired = 5)
        assertEquals(base, StripTest.decode(base.encode()))
    }

    @Test
    fun linearTestSurvivesARestartAndOldOnesStayInStops() {
        val done = StripTest(10.0, default.copy(linear = true, linearStep = 5.0), fired = 5)
        assertEquals(done, StripTest.decode(done.encode()))
        val old = """{"baseSeconds":10.0,"setup":{"count":3},"fired":3}"""
        assertEquals(listOf("−½", "0", "+½"), StripTest.decode(old)!!.rows.map { it.label })
    }

    @Test
    fun tooShortDeltaIsFoundBeforeTheFirstStrip() {
        val fine = default.copy(step = StopStep.EIGHTH)
        assertNull(StripTest.problem(10.0, fine, 0))
        assertEquals("STRIP 2: TOO SHORT · MIN 0.30 s", StripTest.problem(2.0, fine, 0))
        assertNull(StripTest.problem(2.0, fine.copy(mode = StripMode.SEPARATE), 0))
        assertNotNull(StripTest.problem(600.0, default, 0))
    }

    @Test
    fun savedTestSurvivesButAnInterruptedOneIsStopped() {
        val done = StripTest(10.0, default, fired = 5)
        assertEquals(done, StripTest.decode(done.encode()))
        val half = StripTest(10.0, default, fired = 2)
        assertEquals(half.copy(stopped = true), StripTest.decode(half.encode()))
        assertNull(StripTest.decode(StripTest(10.0, default).encode()))
        assertNull(StripTest.decode("rubbish"))
    }

    private class Rig(private val test: TestScope) {
        val plug = FakeEnlargerPlugClient(clock = { test.currentTime })
        val controller =
            EnlargerController(test.backgroundScope, { test.currentTime }, {}, plug)
        val cues = mutableListOf<Pair<Cue, Long>>()
        val strips = StripSequencer(
            controller, test.backgroundScope, { test.currentTime }, { cues += it to test.currentTime },
        )
        val current get() = strips.test.value
        val now get() = test.currentTime

        fun fire(setup: StripSetup = StripSetup(), base: Double = 10.0, offset: Int = 0) =
            strips.fireNext(base, setup, offset, countIn = false)

        /** The button on the plug itself. */
        fun lightByHand() {
            test.backgroundScope.launch { plug.switchOn(100.0) }
        }

        fun pass(ms: Long) {
            test.advanceTimeBy(ms)
            test.runCurrent()
        }
    }

    private fun rig(block: Rig.() -> Unit) = runTest {
        Rig(this).apply {
            controller.setForeground(true)
            pass(500)
            block()
        }
    }

    @Test
    fun fullCumulativeTestAppliesTheOffsetPerFiring() = rig {
        repeat(5) {
            assertNull(fire(offset = 100))
            pass(8000)
        }
        assertEquals(
            listOf("ON 5.1", "ON 2.17", "ON 3.03", "ON 4.24", "ON 5.96"),
            plug.commands,
        )
        assertTrue(current!!.complete)
        fire()
        pass(8000)
        assertEquals(5, plug.commands.size)
    }

    @Test
    fun pausesAfterEveryStripAndIgnoresPressesDuringOne() = rig {
        fire()
        pass(1000)
        fire()
        pass(60_000)
        assertEquals(1, current!!.fired)
        assertEquals("COVER STRIP 1", current!!.cardHint)
        assertEquals(1, plug.commands.size)
    }

    @Test
    fun runningTestIgnoresAChangedBaseOrSetup() = rig {
        fire()
        pass(8000)
        fire(base = 50.0, setup = StripSetup(count = 3))
        pass(8000)
        assertEquals("ON 2.07", plug.commands.last())
    }

    @Test
    fun stopEndsTheTest() = rig {
        fire()
        pass(8000)
        fire()
        pass(1000)
        controller.stop()
        pass(1000)
        assertTrue(current!!.stopped)
        assertEquals(1, current!!.fired)
        fire()
        pass(1000)
        assertEquals(Phase.Idle, controller.state.value.phase)
        strips.clear()
        fire()
        pass(1000)
        assertEquals("ON 5.0", plug.commands.last())
    }

    @Test
    fun stopDuringTheFirstStripWaitsForNewInBothModes() = rig {
        for (setup in listOf(StripSetup(), auto)) {
            fire(setup)
            pass(1000)
            assertTrue(plug.lampOn)
            val sent = plug.commands.size
            strips.stop()
            pass(200)
            assertFalse(plug.lampOn)
            assertEquals("OFF", plug.commands[sent])
            assertTrue(current!!.stopped)
            assertEquals(0, current!!.fired)
            pass(60_000)
            fire(setup)
            pass(1000)
            assertEquals(1, plug.commands.drop(sent).size)
            assertTrue(strips.clear())
            assertNull(current)
        }
    }

    @Test
    fun doubtfulExposureEndsTheTest() = rig {
        fire()
        pass(8000)
        plug.loseNextOnResponse = true
        fire()
        pass(10_000)
        assertTrue(controller.state.value.checkPaper)
        assertTrue(current!!.stopped)
        assertFalse(plug.lampOn)
    }

    @Test
    fun stripThatNeverFiredCanBeRepeated() = rig {
        fire()
        pass(8000)
        plug.offline = true
        fire()
        pass(1000)
        assertTrue(current!!.running)
        assertEquals(1, current!!.fired)
        plug.offline = false
        pass(6000)
        fire()
        pass(8000)
        assertEquals(2, current!!.fired)
        assertEquals(listOf("ON 5.0", "ON 2.07"), plug.commands)
    }

    @Test
    fun blockedStartCreatesNoTest() = rig {
        controller.toggleFocus(300)
        pass(500)
        fire()
        assertNull(current)
        assertEquals("FOCUS IS ON", controller.state.value.notice?.text)
    }

    @Test
    fun endBetweenStripsKeepsFinishedOnes() = rig {
        fire()
        pass(8000)
        strips.end()
        assertTrue(current!!.stopped)
        assertEquals(1, current!!.fired)
        pass(1000)
        assertTrue(strips.clear())
        assertNull(current)
    }

    @Test
    fun doubleTapOnEndDoesNotPressNewInBothModes() = rig {
        for (setup in listOf(StripSetup(), auto)) {
            fire(setup)
            pass(2000)
            // AUTO waits for START, and offers END, only after the app was left.
            strips.setForeground(false)
            pass(6000)
            strips.setForeground(true)
            assertTrue(current!!.running)
            assertFalse(strips.clear())
            strips.end()
            pass(StripSequencer.GUARD_MS - 1)
            assertFalse(strips.clear())
            assertTrue(current!!.stopped)
            pass(1)
            assertTrue(strips.clear())
            assertNull(current)
            fire(setup)
            pass(1000)
            assertTrue(current!!.running)
            strips.stop()
            pass(1000)
            strips.clear()
        }
    }

    @Test
    fun newWorksAtOnceAfterACompletedTest() = rig {
        fire(auto)
        pass(90_000)
        assertTrue(current!!.complete)
        assertTrue(strips.clear())
        assertNull(current)
    }

    private val auto = StripSetup(auto = true, gapSeconds = 5)

    @Test
    fun autoFiresAllStripsWithBeepsInTheGap() = rig {
        fire(auto)
        pass(6000)
        assertEquals(1, current!!.fired)
        assertEquals(1, plug.commands.size)
        val gapEnd = strips.gapEndsAtMs.value!!
        pass(5000)
        assertEquals(listOf(3000L, 2000L, 1000L), cues.map { gapEnd - it.second })
        assertTrue(cues.all { it.first == Cue.COUNT_IN })
        assertEquals(listOf("ON 5.0", "ON 2.07"), plug.commands)
        pass(60_000)
        assertTrue(current!!.complete)
        assertEquals(listOf("ON 5.0", "ON 2.07", "ON 2.93", "ON 4.14", "ON 5.86"), plug.commands)
        assertNull(strips.gapEndsAtMs.value)
    }

    @Test
    fun stopInTheGapEndsAutoAndNothingFiresLater() = rig {
        fire(auto)
        pass(7000)
        assertNotNull(strips.gapEndsAtMs.value)
        fire(auto)
        val beeps = cues.size
        strips.stop()
        assertNull(strips.gapEndsAtMs.value)
        pass(60_000)
        assertTrue(current!!.stopped)
        assertEquals(1, current!!.fired)
        // The plug has already confirmed OFF, so nothing at all is sent.
        assertEquals(listOf("ON 5.0"), plug.commands)
        assertEquals(beeps, cues.size)
        assertTrue(strips.clear())
        assertNull(current)
    }

    @Test
    fun stopAtTheLastMomentOfTheGapFiresNothing() = rig {
        fire(auto)
        pass(6000)
        pass(strips.gapEndsAtMs.value!! - now - 1)
        strips.stop()
        pass(60_000)
        assertEquals(listOf("ON 5.0"), plug.commands)
    }

    @Test
    fun stopInTheGapSwitchesOffALampLitByHand() = rig {
        fire(auto.copy(gapSeconds = 30))
        pass(7000)
        lightByHand()
        pass(6000)
        assertEquals(true, controller.state.value.output)
        strips.stop()
        pass(1000)
        assertFalse(plug.lampOn)
        assertTrue(current!!.stopped)
        assertEquals(1, current!!.fired)
    }

    @Test
    fun stopDuringAnAutoStripEndsTheTest() = rig {
        fire(auto)
        pass(12_000)
        assertEquals(2, plug.commands.size)
        strips.stop()
        pass(200)
        assertFalse(plug.lampOn)
        pass(120_000)
        assertNull(strips.gapEndsAtMs.value)
        assertEquals(listOf("ON 5.0", "ON 2.07", "OFF"), plug.commands)
        assertTrue(current!!.stopped)
        assertEquals(1, current!!.fired)
        assertEquals("OFF", plug.commands.last())
    }

    @Test
    fun autoWaitsForStartAfterLeavingTheApp() = rig {
        fire(auto)
        pass(2000)
        strips.setForeground(false)
        pass(30_000)
        assertEquals(1, plug.commands.size)
        assertTrue(current!!.running)
        strips.setForeground(true)
        pass(30_000)
        assertEquals(1, plug.commands.size)
        fire(auto)
        pass(10_000)
        assertEquals(3, plug.commands.size)
    }

    @Test
    fun autoWaitsForStartWhenThePlugIsGoneAndStopsOnDoubt() = rig {
        fire(auto)
        pass(6000)
        plug.offline = true
        pass(20_000)
        assertEquals(1, plug.commands.size)
        assertTrue(current!!.running)
        plug.offline = false
        pass(6000)
        assertEquals(1, plug.commands.size)
        plug.loseNextOnResponse = true
        fire(auto)
        pass(30_000)
        assertTrue(current!!.stopped)
        assertEquals(1, plug.commands.count { it == "ON 2.07" })
    }
}
