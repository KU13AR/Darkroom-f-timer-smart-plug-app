package cz.kubav.darkroomtimer

import cz.kubav.darkroomtimer.core.StopOutcome
import cz.kubav.darkroomtimer.engine.Cue
import cz.kubav.darkroomtimer.engine.EnlargerController
import cz.kubav.darkroomtimer.engine.Phase
import cz.kubav.darkroomtimer.engine.PlugLink
import cz.kubav.darkroomtimer.engine.PlugPreferences
import cz.kubav.darkroomtimer.plug.FakeEnlargerPlugClient
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class EnlargerControllerTest {
    private class Rig(private val test: TestScope) {
        val plug = FakeEnlargerPlugClient(clock = { test.currentTime })
        val cues = mutableListOf<Cue>()
        val failures = mutableListOf<Pair<Int, StopOutcome>>()
        val controller = EnlargerController(
            scope = test.backgroundScope,
            clock = { test.currentTime },
            cue = { cues += it },
            client = plug,
            onStopFailure = { retries, outcome -> failures += retries to outcome },
        )
        val state get() = controller.state.value
        val onCommands get() = plug.commands.count { it.startsWith("ON") }

        fun connect() {
            controller.setForeground(true)
            pass(500)
        }

        fun pass(ms: Long) {
            test.advanceTimeBy(ms)
            test.runCurrent()
        }
    }

    private fun rig(connect: Boolean = true, block: Rig.() -> Unit) = runTest {
        Rig(this).apply {
            if (connect) connect()
            block()
        }
    }

    @Test
    fun normalExposure() = rig {
        assertEquals(PlugLink.OK, state.link)
        controller.start(10.0, 0)
        pass(200)
        assertTrue(state.phase is Phase.Exposing)
        assertEquals("ENLARGER ON", state.rightStatus)
        assertTrue(plug.lampOn)
        pass(11_000)
        assertEquals(Phase.Idle, state.phase)
        assertEquals("ENLARGER OFF", state.rightStatus)
        assertEquals(listOf("ON 10.0"), plug.commands)
        assertEquals(9, cues.count { it == Cue.TICK })
        assertEquals(1, cues.count { it == Cue.END })
    }

    @Test
    fun relayOffsetIsAppliedPerFiring() = rig {
        controller.start(2.0, 120)
        pass(4000)
        controller.start(2.0, 120)
        pass(4000)
        assertEquals(listOf("ON 2.12", "ON 2.12"), plug.commands)
    }

    @Test
    fun shortExposureIsBlockedWithMessage() = rig {
        controller.start(0.2, 0)
        pass(1000)
        assertEquals(Phase.Idle, state.phase)
        assertNotNull(state.notice)
        assertEquals(0, onCommands)
    }

    @Test
    fun secondStartDuringExposureIsIgnored() = rig {
        controller.start(5.0, 0)
        controller.start(5.0, 0)
        pass(1000)
        controller.start(5.0, 0)
        pass(6000)
        assertEquals(1, onCommands)
    }

    @Test
    fun lostStartResponseSwitchesOffAndNeverRefires() = rig {
        plug.loseNextOnResponse = true
        controller.start(30.0, 0)
        pass(2000)
        assertTrue(plug.lampOn)
        pass(2000)
        assertFalse(plug.lampOn)
        pass(60_000)
        assertEquals(Phase.Idle, state.phase)
        assertEquals("CHECK PAPER", state.rightStatus)
        assertEquals(1, onCommands)
        controller.start(5.0, 0)
        pass(1000)
        assertEquals(1, onCommands)
        controller.acknowledgePaper()
        controller.start(5.0, 0)
        pass(1000)
        assertEquals(2, onCommands)
    }

    @Test
    fun startTimeoutWhileOfflineBecomesStopFailed() = rig {
        controller.start(30.0, 0)
        pass(60)
        plug.offline = true
        pass(4000)
        assertEquals(Phase.StopFailed, state.phase)
        plug.offline = false
        pass(3000)
        assertEquals(Phase.Idle, state.phase)
        assertTrue(state.checkPaper)
        assertEquals(1, onCommands)
    }

    @Test
    fun offlineBeforeStartFiresNothing() = rig {
        plug.offline = true
        controller.start(5.0, 0)
        pass(1000)
        assertEquals(Phase.Idle, state.phase)
        assertFalse(state.checkPaper)
        assertEquals(0, onCommands)
    }

    @Test
    fun stopDuringStartCancelsAndChecksPaper() = rig {
        plug.latencyMs = 500
        controller.start(30.0, 0)
        pass(700)
        assertEquals(Phase.Starting(30.0, sent = true), state.phase)
        controller.stop()
        pass(5000)
        assertEquals(Phase.Idle, state.phase)
        assertFalse(plug.lampOn)
        assertTrue(state.checkPaper)
        assertEquals(1, onCommands)
    }

    @Test
    fun lateStartAfterStopIsSwitchedOffAgain() = rig {
        plug.latencyMs = 100
        controller.start(30.0, 0)
        pass(150)
        controller.stop()
        pass(250)
        // The cancelled ON overtakes our OFF.
        plug.forceOn()
        pass(3000)
        assertFalse(plug.lampOn)
        assertEquals(Phase.Idle, state.phase)
        assertEquals(2, plug.commands.count { it == "OFF" })
    }

    @Test
    fun stopDuringExposure() = rig {
        controller.start(30.0, 0)
        pass(3000)
        controller.stop()
        pass(41)
        assertFalse(plug.lampOn)
        pass(500)
        assertEquals(Phase.Idle, state.phase)
        assertFalse(state.checkPaper)
        assertFalse(cues.contains(Cue.END))
    }

    @Test
    fun stopFailedWithinThreeSecondsThenKeepsRetrying() = rig {
        controller.start(300.0, 0)
        pass(3000)
        plug.offline = true
        plug.latencyMs = 800
        controller.stop()
        pass(3000)
        assertEquals("STOP FAILED", state.rightStatus)
        val attempts = plug.commands.count { it == "OFF" }
        pass(10_000)
        assertTrue(plug.commands.count { it == "OFF" } > attempts)
        assertTrue(plug.lampOn)
        plug.offline = false
        plug.latencyMs = 40
        controller.stop()
        pass(200)
        assertFalse(plug.lampOn)
        assertEquals(Phase.Idle, state.phase)
    }

    @Test
    fun wifiLossKeepsCountingThenVerifies() = rig {
        controller.start(5.0, 0)
        pass(200)
        plug.offline = true
        pass(3000)
        assertTrue(state.phase is Phase.Exposing)
        assertEquals("PLUG OFFLINE", state.leftStatus)
        assertEquals("ENLARGER ON", state.rightStatus)
        pass(3000)
        assertEquals("VERIFY PLUG", state.rightStatus)
        assertTrue(cues.contains(Cue.END))
        controller.start(5.0, 0)
        pass(20_000)
        assertEquals("VERIFY PLUG", state.rightStatus)
        plug.offline = false
        pass(2000)
        assertEquals(Phase.Idle, state.phase)
        assertEquals(PlugLink.OK, state.link)
        assertEquals("ENLARGER OFF", state.rightStatus)
        assertEquals(1, onCommands)
    }

    @Test
    fun wasOnMakesTheExposureInvalid() = rig {
        plug.forcedWasOn = true
        controller.start(5.0, 0)
        pass(1000)
        assertFalse(plug.lampOn)
        assertEquals("CHECK PAPER", state.rightStatus)
        assertEquals(1, onCommands)
    }

    @Test
    fun outputStillOnAfterTheEndIsForcedOff() = rig {
        controller.start(5.0, 0)
        pass(4000)
        plug.forceOn()
        pass(2500)
        assertFalse(plug.lampOn)
        assertEquals(Phase.Idle, state.phase)
        assertTrue(state.checkPaper)
    }

    @Test
    fun missingPlugTimerIsSwitchedOffAtTheEnd() = rig {
        plug.ignoreToggleAfter = true
        controller.start(5.0, 0)
        pass(1000)
        assertTrue(state.checkPaper)
        assertTrue(plug.lampOn)
        pass(4250)
        assertFalse(plug.lampOn)
    }

    @Test
    fun roundedPlugTimerIsReported() = rig {
        plug.echoOverride = 14.0
        controller.start(14.14, 0)
        pass(1000)
        assertTrue(state.phase is Phase.Exposing)
        assertTrue(state.checkPaper)
        assertEquals("PLUG TIMER SET TO 14.0 s", state.notice?.text)
    }

    @Test
    fun autoTimersBlockUntilDisabled() = rig(connect = false) {
        plug.autoOff = true
        connect()
        assertEquals("AUTO TIMER ON", state.leftStatus)
        controller.start(5.0, 0)
        controller.toggleFocus(300)
        pass(1000)
        assertEquals(0, onCommands)
        controller.disableAutoTimers()
        pass(1000)
        assertEquals(PlugLink.OK, state.link)
    }

    @Test
    fun rejectsGen1AndLogin() {
        rig(connect = false) {
            plug.gen = 1
            connect()
            assertEquals("BAD GEN1", state.leftStatus)
        }
        rig(connect = false) {
            plug.authEnabled = true
            connect()
            assertEquals("AUTH ERROR", state.leftStatus)
        }
        rig(connect = false) {
            plug.hasRelay = false
            connect()
            assertEquals("NO RELAY", state.leftStatus)
            assertEquals(null, state.output)
        }
    }

    @Test
    fun outputAlreadyOnBlocksStart() = rig(connect = false) {
        plug.forceOn()
        connect()
        assertEquals("ENLARGER ON", state.rightStatus)
        controller.start(5.0, 0)
        pass(1000)
        assertEquals(0, onCommands)
        controller.stop()
        pass(500)
        controller.start(5.0, 0)
        pass(500)
        assertEquals(1, onCommands)
    }

    @Test
    fun outputTurnedOnBehindOurBackBlocksStart() = rig {
        plug.forceOn()
        controller.start(5.0, 0)
        pass(1000)
        assertEquals(0, onCommands)
        assertEquals("ENLARGER ON", state.rightStatus)
    }

    @Test
    fun focusBlocksStartAndEndsWithThePlugTimer() = rig {
        controller.toggleFocus(60)
        pass(500)
        assertEquals(Phase.Focus, state.phase)
        // Switched on a few network round trips after the tap, for 60 s.
        assertTrue(state.focusEndsAtMs in 60_000L..61_000L + 60_000L)
        controller.start(5.0, 0)
        pass(500)
        assertEquals("FOCUS IS ON", state.notice?.text)
        assertEquals(listOf("ON 60.0"), plug.commands)
        pass(64_000)
        assertEquals(Phase.Idle, state.phase)
    }

    @Test
    fun focusTogglesOff() = rig {
        controller.toggleFocus(300)
        pass(500)
        controller.toggleFocus(300)
        pass(500)
        assertEquals(Phase.Idle, state.phase)
        assertFalse(plug.lampOn)
    }

    @Test
    fun countInThenExposure() = rig {
        controller.start(5.0, 0, countIn = true)
        pass(3900)
        assertEquals(0, onCommands)
        assertEquals(4, cues.count { it == Cue.COUNT_IN })
        pass(300)
        assertEquals(1, onCommands)
    }

    @Test
    fun stopCancelsCountIn() = rig {
        controller.start(5.0, 0, countIn = true)
        pass(2000)
        controller.stop()
        pass(10_000)
        assertEquals(Phase.Idle, state.phase)
        assertTrue(plug.commands.isEmpty())
    }

    @Test
    fun weakBulbIsOnlyANotice() = rig {
        plug.lampWatts = 3.0
        controller.start(6.0, 0)
        pass(3000)
        assertEquals("BULB CHECK", state.rightStatus)
        assertTrue(state.phase is Phase.Exposing)
        pass(5000)
        assertEquals(Phase.Idle, state.phase)
        assertFalse(state.checkPaper)
    }

    @Test
    fun missingPowerReadingIsNotAWeakBulb() = rig {
        plug.lampWatts = null
        controller.start(6.0, 0)
        pass(3000)
        assertFalse(state.bulbCheck)
    }

    @Test
    fun plugPreferencesAreAppliedOnConnect() = rig {
        plug.ledSupported = false
        controller.setPreferences(PlugPreferences(ledOn = true, initialStateOff = true))
        pass(1000)
        assertEquals("off", plug.initialState)
        assertTrue(state.ledUnsupported)
        assertEquals(PlugLink.OK, state.link)
    }

    @Test
    fun ledFollowsTheSettingBothWays() = rig {
        assertEquals(true, plug.ledOn)
        controller.setPreferences(PlugPreferences(ledOn = false))
        pass(1000)
        assertEquals(false, plug.ledOn)
        controller.setPreferences(PlugPreferences(ledOn = true))
        pass(1000)
        assertEquals(true, plug.ledOn)
        assertEquals(PlugLink.OK, state.link)
    }

    /** FOCUS on, then the plug gets out of reach before the lamp is switched off. */
    private fun Rig.stopFailedInFocus() {
        controller.toggleFocus(300)
        pass(500)
        plug.offline = true
        controller.stop()
        pass(3000)
        assertEquals(Phase.StopFailed, state.phase)
        assertEquals("STOP FAILED", state.rightStatus)
        assertEquals(StopOutcome.OPEN, failures.single().second)
    }

    @Test
    fun lossOfTheConnectionAloneIsNotAFailedStop() = rig {
        controller.toggleFocus(300)
        pass(500)
        plug.offline = true
        pass(20_000)
        assertEquals(Phase.Focus, state.phase)
        assertEquals("PLUG OFFLINE", state.leftStatus)
        assertEquals("VERIFY PLUG", state.rightStatus)
        assertTrue(failures.isEmpty())
    }

    @Test
    fun lostAnswerToOffIsSettledByTheStatus() = rig {
        controller.toggleFocus(300)
        pass(500)
        plug.loseOffResponses = true
        controller.stop()
        pass(500)
        assertEquals(Phase.Idle, state.phase)
        assertEquals("ENLARGER OFF", state.rightStatus)
        assertTrue(failures.isEmpty())
    }

    @Test
    fun stopFailedClosesItselfWhenTheConnectionReturns() = rig {
        stopFailedInFocus()
        plug.offline = false
        plug.loseOffResponses = true
        pass(1200)
        assertEquals(Phase.Idle, state.phase)
        assertEquals(false, state.output)
        assertEquals("ENLARGER OFF CONFIRMED", state.notice?.text)
        assertFalse(plug.lampOn)
        assertEquals(StopOutcome.CONFIRMED, failures.last().second)
        assertTrue(failures.last().first > failures.first().first)
        pass(500)
        assertEquals(PlugLink.OK, state.link)
    }

    @Test
    fun returnOfTheAppOrWifiSendsOffAtOnce() = rig {
        stopFailedInFocus()
        plug.offline = false
        controller.retryOff()
        pass(81)
        assertEquals(Phase.Idle, state.phase)
        assertFalse(plug.lampOn)
    }

    @Test
    fun retryDoesNothingWithoutAnUnconfirmedStop() = rig {
        controller.start(5.0, 0)
        pass(1000)
        controller.retryOff()
        controller.lightIsOff()
        pass(1000)
        assertTrue(state.phase is Phase.Exposing)
        assertEquals(listOf("ON 5.0"), plug.commands)
    }

    @Test
    fun hammeringOffDoesNotCutOffTheAttempts() = rig {
        stopFailedInFocus()
        plug.offline = false
        plug.latencyMs = 450
        repeat(15) {
            controller.stop()
            pass(200)
        }
        assertEquals(Phase.Idle, state.phase)
        assertFalse(plug.lampOn)
    }

    @Test
    fun leavingStopFailedKeepsSendingOffAndBlocksExposures() = rig {
        stopFailedInFocus()
        controller.lightIsOff()
        assertEquals(Phase.Idle, state.phase)
        assertEquals("PLUG OFFLINE", state.leftStatus)
        assertEquals("VERIFY PLUG", state.rightStatus)
        val sent = plug.commands.count { it == "OFF" }
        assertFalse(controller.start(5.0, 0))
        assertEquals("PLUG OFFLINE", state.notice?.text)
        controller.toggleFocus(300)
        controller.setForeground(false)
        controller.setForeground(true)
        controller.setPreferences(PlugPreferences(ledOn = false))
        pass(10_000)
        assertEquals("PLUG OFFLINE", state.leftStatus)
        assertEquals("VERIFY PLUG", state.rightStatus)
        assertTrue(plug.commands.count { it == "OFF" } > sent)
        assertEquals(1, onCommands)

        plug.offline = false
        pass(1700)
        assertEquals("ENLARGER OFF CONFIRMED", state.notice?.text)
        assertEquals("ENLARGER OFF", state.rightStatus)
        assertFalse(plug.lampOn)
        assertEquals(
            listOf(StopOutcome.OPEN, StopOutcome.LEFT, StopOutcome.LEFT_CONFIRMED),
            failures.map { it.second },
        )
        assertTrue(controller.start(5.0, 0))
        pass(500)
        assertEquals(2, onCommands)
    }

    @Test
    fun anotherPlugEndsThePendingOff() = rig {
        stopFailedInFocus()
        controller.lightIsOff()
        val other = FakeEnlargerPlugClient(clock = { 0L })
        controller.setClient(other)
        val sent = plug.commands.size
        pass(5000)
        assertEquals(sent, plug.commands.size)
        assertEquals(PlugLink.OK, state.link)
        assertFalse(state.offPending)
        assertEquals(StopOutcome.PLUG_CHANGED, failures.last().second)
    }

    @Test
    fun failedStopInAnExposureCanBeLeftToo() = rig {
        controller.start(300.0, 0)
        pass(3000)
        plug.offline = true
        controller.stop()
        pass(3000)
        controller.lightIsOff()
        assertFalse(controller.start(5.0, 0))
        plug.offline = false
        controller.retryOff()
        pass(100)
        assertFalse(plug.lampOn)
        assertFalse(state.offPending)
    }
}
