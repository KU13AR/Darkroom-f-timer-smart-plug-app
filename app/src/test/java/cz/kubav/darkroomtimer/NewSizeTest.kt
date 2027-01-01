package cz.kubav.darkroomtimer

import cz.kubav.darkroomtimer.core.LengthUnit
import cz.kubav.darkroomtimer.core.Negative
import cz.kubav.darkroomtimer.core.NewSize
import cz.kubav.darkroomtimer.core.NewSizeMemory
import cz.kubav.darkroomtimer.core.PrintSize
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Values from docs/NEW-SIZE.md: 10 s, 18×24 cm, f/8 as the old print. */
class NewSizeTest {
    private fun cm(a: Double, b: Double) = PrintSize.Paper(LengthUnit.CM, a, b)
    private fun inch(a: Double, b: Double) = PrintSize.Paper(LengthUnit.IN, a, b)
    private val big = cm(30.0, 40.0)

    private fun check(seconds: Double, stops: Double, size: NewSize) {
        assertEquals(seconds, size.seconds, 0.0001)
        assertEquals(stops, size.stops, 0.0006)
    }

    @Test
    fun `35 mm`() {
        check(10.0, 0.0, NewSize(new = cm(18.0, 24.0)))
        check(24.9548, 1.319, NewSize(new = big))
        check(14.5569, 0.542, NewSize(new = cm(21.0, 29.7)))
        check(18.2343, 0.867, NewSize(old = inch(8.0, 10.0), new = inch(11.0, 14.0)))
    }

    @Test
    fun `roll film`() {
        check(23.7327, 1.247, NewSize(negative = Negative.F645, new = big))
        check(22.7550, 1.186, NewSize(negative = Negative.F66, new = big))
        check(22.7550, 1.186, NewSize(negative = Negative.F67, new = big))
        check(22.3152, 1.158, NewSize(negative = Negative.F69, new = big))
    }

    @Test
    fun `a crop counts the whole projected image`() {
        check(20.5860, 1.042, NewSize(new = PrintSize.Crop(LengthUnit.CM, 36.0)))
        // The whole negative on 18×24 cm is 24 cm wide.
        check(10.0, 0.0, NewSize(new = PrintSize.Crop(LengthUnit.CM, 24.0)))
    }

    @Test
    fun `the order of the sides does not matter`() {
        assertEquals(NewSize(new = big).seconds, NewSize(new = cm(40.0, 30.0)).seconds, 1e-9)
    }

    @Test
    fun `one aperture stop doubles or halves`() {
        check(49.9097, 2.319, NewSize(new = big, newAperture = 4))
        check(12.4774, 0.319, NewSize(new = big, newAperture = 2))
        check(24.9548, 1.319, NewSize(new = big, oldAperture = 5, newAperture = 5))
    }

    @Test
    fun `the new aperture follows the old one but not the other way`() {
        val f11 = NewSize().withAperture(ofOld = true, 1)
        assertEquals(4 to 4, f11.oldAperture to f11.newAperture)
        val back = f11.withAperture(ofOld = false, -1)
        assertEquals(4 to 3, back.oldAperture to back.newAperture)
        assertEquals(6, NewSize(oldAperture = 6).withAperture(ofOld = true, 1).oldAperture)
        assertEquals(0, NewSize(newAperture = 0).withAperture(ofOld = false, -1).newAperture)
    }

    @Test
    fun `stops are shown to the nearest third`() {
        assertEquals("+1⅓ STOP", NewSize().stopsLabel)
        assertEquals("0 STOP", NewSize(new = cm(18.0, 24.0)).stopsLabel)
        assertEquals("−1⅓ STOP", NewSize(old = big, new = cm(18.0, 24.0)).stopsLabel)
        assertEquals("+⅔ STOP", NewSize(new = cm(21.0, 29.7)).stopsLabel)
        assertEquals("LESS THAN ⅓ STOP", NewSize(new = cm(20.0, 25.0)).stopsLabel)
    }

    @Test
    fun `limits are reported and never clamped`() {
        assertNull(NewSize().problem(linear = false))
        val long = NewSize(oldSeconds = 300.0)
        assertEquals("TOO LONG\nMAX 600 s", long.problem(linear = false))
        assertNull(long.problem(linear = true))
        assertTrue(NewSize(oldSeconds = 0.5, old = big, new = cm(10.0, 15.0)).problem(true)!!.startsWith("TOO SHORT"))
    }

    @Test
    fun labels() {
        assertEquals("18×24 CM", cm(18.0, 24.0).label)
        assertEquals("21×29.7", cm(21.0, 29.7).sides)
        assertEquals("9½×12 IN", inch(9.5, 12.0).label)
        assertEquals("CROP 36 CM", PrintSize.Crop(LengthUnit.CM, 36.0).label)
    }

    @Test
    fun `own sizes are kept for each unit`() {
        val memory = NewSizeMemory().withOwn(cm(21.0, 29.7)).withOwn(inch(8.5, 11.0)).copy(negative = Negative.F67)
        val read = NewSizeMemory.decode(memory.encode())!!
        assertEquals(memory, read)
        assertEquals(cm(21.0, 29.7), read.own(LengthUnit.CM))
        assertEquals(inch(8.5, 11.0), read.own(LengthUnit.IN))
        assertNull(NewSizeMemory().own(LengthUnit.CM))
        assertNull(NewSizeMemory(ownCm = listOf(1.0, 999.0)).own(LengthUnit.CM))
        assertNull(NewSizeMemory.decode("broken"))
    }
}
