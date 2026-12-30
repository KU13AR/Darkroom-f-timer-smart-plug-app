package cz.kubav.darkroomtimer

import cz.kubav.darkroomtimer.core.ExposureTiming
import cz.kubav.darkroomtimer.core.FStop
import cz.kubav.darkroomtimer.core.KeyGate
import cz.kubav.darkroomtimer.core.KeyKind
import cz.kubav.darkroomtimer.core.PrivateIpv4
import cz.kubav.darkroomtimer.core.StopStep
import java.util.Locale
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class CoreTest {
    private val original = Locale.getDefault()

    @Before
    fun czechPhone() = Locale.setDefault(Locale.forLanguageTag("cs-CZ"))

    @After
    fun restore() = Locale.setDefault(original)

    @Test
    fun halfStopExample() {
        val seconds = FStop.exposureSeconds(10.0, StopStep.HALF.units)
        assertEquals("14.1", ExposureTiming.formatSeconds(seconds))
        assertEquals(ExposureTiming.Plan.Ready(seconds, 14.14), ExposureTiming.plan(seconds, 0))
    }

    @Test
    fun wholeStopsDoubleAndHalve() {
        assertEquals(20.0, FStop.exposureSeconds(10.0, 24), 1e-9)
        assertEquals(5.0, FStop.exposureSeconds(10.0, -24), 1e-9)
        assertEquals(10.0, FStop.exposureSeconds(10.0, 0), 0.0)
    }

    @Test
    fun noDriftAfterManySteps() {
        for (step in StopStep.entries) {
            var offset = 0
            repeat(1000) { offset += step.units }
            repeat(1000) { offset -= step.units }
            assertEquals(10.0, FStop.exposureSeconds(10.0, offset), 0.0)
        }
        assertEquals(24, StopStep.THIRD.units * 3)
    }

    @Test
    fun offsetsInLowestTerms() {
        val expected = mapOf(
            0 to "0", 12 to "+½", 8 to "+⅓", 16 to "+⅔", 6 to "+¼", 18 to "+¾", 3 to "+⅛",
            21 to "+⅞", 4 to "+⅙", 14 to "+7/12", 1 to "+1/24", 24 to "+1", 36 to "+1½",
            38 to "+1 7/12", -12 to "−½", -32 to "−1⅓", 120 to "+5",
        )
        expected.forEach { (units, text) -> assertEquals(text, FStop.formatOffset(units)) }
    }

    @Test
    fun singularAndPluralStops() {
    }

    @Test
    fun displayUsesDecimalPointAndSwitchesPrecision() {
        assertEquals("0.71", ExposureTiming.formatSeconds(0.7071))
        assertEquals("0.99", ExposureTiming.formatSeconds(0.994))
        assertEquals("1.0", ExposureTiming.formatSeconds(0.996))
        assertEquals("900.0", ExposureTiming.formatSeconds(900.0))
        assertEquals("0.00", ExposureTiming.formatSeconds(-1.0))
    }

    @Test
    fun relayOffsetSignAndRounding() {
        assertEquals(10.25, sent(10.0, 250), 0.0)
        assertEquals(9.75, sent(10.0, -250), 0.0)
        assertEquals(1.24, sent(1.235, 0), 0.0)
        assertEquals(0.1, sent(0.3, -200), 0.0)
    }

    @Test
    fun tooShortOrLongIsBlockedNotClamped() {
        assertTrue(ExposureTiming.plan(0.29, 0) is ExposureTiming.Plan.Blocked)
        assertTrue(ExposureTiming.plan(0.29, 500) is ExposureTiming.Plan.Blocked)
        assertTrue(ExposureTiming.plan(0.3, -250) is ExposureTiming.Plan.Blocked)
        assertTrue(ExposureTiming.plan(900.1, 0) is ExposureTiming.Plan.Blocked)
        assertTrue(ExposureTiming.plan(Double.NaN, 0) is ExposureTiming.Plan.Blocked)
        assertTrue(ExposureTiming.plan(0.3, 0) is ExposureTiming.Plan.Ready)
        assertTrue(ExposureTiming.plan(900.0, 0) is ExposureTiming.Plan.Ready)
    }

    @Test
    fun onlyPrivateAddresses() {
        listOf("192.168.33.1", "10.0.0.1", "172.16.0.1", "172.31.255.255")
            .forEach { assertTrue(it, PrivateIpv4.isAllowed(it)) }
        listOf(
            "8.8.8.8", "172.15.0.1", "172.32.0.1", "192.169.1.1", "127.0.0.1", "shelly.local",
            "192.168.1", "192.168.1.256", "192.168.1.1.1", "192.168.1.", "192.168.01.1",
            "192.168.1.1:80", " 192.168.1.1", "192.168.1.1@8.8.8.8", "",
        ).forEach { assertFalse(it, PrivateIpv4.isAllowed(it)) }
        assertTrue(PrivateIpv4.isAllowed("127.0.0.1", allowLoopback = true))
        assertFalse(PrivateIpv4.isAllowed("127.0.0.2", allowLoopback = true))
    }

    @Test
    fun heldEnterFiresOnce() {
        val gate = KeyGate()
        var fired = 0
        for (i in 0..50) {
            val d = gate.onKey(KeyKind.TRIGGER, true, i, 1000L + i * 50, true, false)
            assertTrue(d.consume)
            if (d.trigger) fired++
        }
        assertEquals(1, fired)
    }

    @Test
    fun keysAreDebounced() {
        val gate = KeyGate()
        fun press(at: Long) = gate.onKey(KeyKind.TRIGGER, true, 0, at, true, false).trigger
        assertTrue(press(1000))
        assertFalse(press(1299))
        assertTrue(press(1300))
    }

    @Test
    fun volumeKeysAreAlwaysConsumed() {
        val gate = KeyGate()
        assertEquals(
            KeyGate.Decision(consume = true, trigger = false),
            gate.onKey(KeyKind.VOLUME, true, 0, 1000, true, false),
        )
        assertEquals(
            KeyGate.Decision(consume = true, trigger = false),
            gate.onKey(KeyKind.VOLUME, true, 0, 1000, false, true),
        )
        assertTrue(gate.onKey(KeyKind.VOLUME, true, 0, 1000, true, true).trigger)
    }

    @Test
    fun triggersAreConsumedButIdleBehindOverlays() {
        assertEquals(
            KeyGate.Decision(consume = true, trigger = false),
            KeyGate().onKey(KeyKind.TRIGGER, true, 0, 1000, false, false),
        )
    }

    @Test
    fun releaseIsReportedOnlyForKeysThatTrigger() {
        val gate = KeyGate()
        assertTrue(gate.onKey(KeyKind.TRIGGER, false, 0, 1000, true, false).release)
        assertTrue(gate.onKey(KeyKind.VOLUME, false, 0, 1000, true, true).release)
        assertFalse(gate.onKey(KeyKind.VOLUME, false, 0, 1000, true, false).release)
        assertFalse(gate.onKey(KeyKind.TRIGGER, true, 0, 1000, true, false).release)
    }

    @Test
    fun steppedTimesIncludeTheOffsetAndRespectTheLimits() {
        fun shown(base: Double, offset: Int, step: Int, movesBase: Boolean = false) =
            ExposureTiming.stepped(base, offset, step, movesBase)?.let(ExposureTiming::formatSeconds)
        assertEquals("5.6", shown(7.9, 0, -12))
        assertEquals("11.2", shown(7.9, 0, 12))
        assertEquals("15.8", shown(7.9, 12, 12))
        assertEquals(null, shown(7.9, FStop.MAX_OFFSET_UNITS, 3))
        assertEquals(null, shown(0.3, 0, -3))
        assertEquals(null, shown(600.0, 0, 12, movesBase = true))
        assertEquals("848.5", shown(600.0, 0, 12))
    }

    private fun sent(target: Double, offsetMs: Int) =
        (ExposureTiming.plan(target, offsetMs) as ExposureTiming.Plan.Ready).sentSeconds
}
