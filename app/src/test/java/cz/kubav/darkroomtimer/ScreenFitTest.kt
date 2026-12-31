package cz.kubav.darkroomtimer

import cz.kubav.darkroomtimer.core.ScreenFit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ScreenFitTest {
    @Test
    fun phonesKeepTheirSizeAndLayout() {
        for ((w, h) in listOf(360f to 640f, 360f to 740f, 411f to 923f, 599f to 960f, 923f to 411f)) {
            assertEquals(ScreenFit(wide = false, scale = 1f), ScreenFit.of(w, h, tablet = false))
        }
    }

    @Test
    fun tabletsAreWideOnlyInLandscape() {
        assertEquals(ScreenFit(wide = true, scale = 1f), ScreenFit.of(1280f, 800f, tablet = true))
        assertEquals(0.75f, ScreenFit.of(960f, 600f, tablet = true).scale, 0.001f)
        assertFalse(ScreenFit.of(800f, 1280f, tablet = true).wide)
        assertEquals(1.48f, ScreenFit.of(800f, 1280f, tablet = true).scale, 0.01f)
    }

    @Test
    fun theDrawnLayoutAlwaysFits() {
        for ((w, h) in listOf(960f to 600f, 1024f to 552f, 1024f to 768f, 1280f to 800f, 1366f to 1024f, 840f to 700f)) {
            val fit = ScreenFit.of(w, h, tablet = true)
            assertTrue(fit.wide)
            assertTrue(w / fit.scale >= 1199f && h / fit.scale >= 799f)
        }
    }
}
