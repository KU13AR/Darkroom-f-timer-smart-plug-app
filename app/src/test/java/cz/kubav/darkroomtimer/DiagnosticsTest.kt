package cz.kubav.darkroomtimer

import cz.kubav.darkroomtimer.core.Diagnostics
import cz.kubav.darkroomtimer.core.SeenPlug
import cz.kubav.darkroomtimer.core.StopFailure
import cz.kubav.darkroomtimer.core.StopOutcome
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class DiagnosticsTest {
    @Test
    fun offlinePlugIsDescribedFromTheLastConnection() {
        val text = Diagnostics.text(
            "0.2.0", "Google Pixel 10 Pro", "17 (API 37)",
            SeenPlug("S3PL-00112EU", "1.4.4", 1), "PLUG OFFLINE", "2026-12-30 18:05", -40,
        )
        assertEquals(
            """
            RedStop 0.2.0
            Device: Google Pixel 10 Pro
            Android: 17 (API 37)
            Plug model: S3PL-00112EU
            Plug firmware: 1.4.4
            Plug status: PLUG OFFLINE
            Plug last seen: 2026-12-30 18:05
            Relay offset: -40 ms
            STOP FAILED: NONE
            """.trimIndent(),
            text,
        )
    }

    @Test
    fun missingValuesAreUnknown() {
        val text = Diagnostics.text(null, " ", null, null, "PLUG OFFLINE", null, 0)
        assertEquals(6, Regex("UNKNOWN").findAll(text).count())
        assertFalse(text.contains("null"))
    }

    @Test
    fun theLastFiveFailedStopsAreKept() {
        var log = emptyList<StopFailure>()
        for (i in 1..7) {
            log = StopFailure.record(log, i.toLong(), "FOCUS", 2, StopOutcome.OPEN)
            log = StopFailure.record(log, 99, "PRINT", i, StopOutcome.CONFIRMED)
        }
        assertEquals(listOf(3L, 4L, 5L, 6L, 7L), log.map { it.atMs })
        assertEquals(log, StopFailure.decode(StopFailure.encode(log)))
        assertEquals(emptyList<StopFailure>(), StopFailure.decode("nonsense"))
        val text = Diagnostics.text("1", "1", "1", null, "PLUG OK", null, 0, log) { "T$it" }
        assertEquals("STOP FAILED: LAST 5", text.lines()[8])
        assertEquals("T7 FOCUS, 7 RETRIES, OFF CONFIRMED", text.lines().last())
    }

    @Test
    fun makerIsNotRepeated() {
        assertEquals("Lenovo TB128XU", Diagnostics.device("LENOVO", "Lenovo TB128XU"))
        assertEquals("Google Pixel 10 Pro", Diagnostics.device("Google", "Pixel 10 Pro"))
    }
}
