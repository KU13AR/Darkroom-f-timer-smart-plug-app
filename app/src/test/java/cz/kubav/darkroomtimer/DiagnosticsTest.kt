package cz.kubav.darkroomtimer

import cz.kubav.darkroomtimer.core.Diagnostics
import cz.kubav.darkroomtimer.core.SeenPlug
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
            Darkroom Timer 0.2.0
            Phone: Google Pixel 10 Pro
            Android: 17 (API 37)
            Plug model: S3PL-00112EU
            Plug firmware: 1.4.4
            Plug status: PLUG OFFLINE
            Plug last seen: 2026-12-30 18:05
            Relay offset: -40 ms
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
}
