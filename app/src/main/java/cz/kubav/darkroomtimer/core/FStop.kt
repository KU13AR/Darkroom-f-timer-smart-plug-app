package cz.kubav.darkroomtimer.core

import kotlin.math.abs
import kotlin.math.pow

/** Offsets are whole numbers of 1/24 stop, so repeated steps never drift. */
object FStop {
    const val UNITS_PER_STOP = 24
    const val MAX_OFFSET_UNITS = 5 * UNITS_PER_STOP

    fun exposureSeconds(baseSeconds: Double, offsetUnits: Int): Double =
        baseSeconds * 2.0.pow(offsetUnits.toDouble() / UNITS_PER_STOP)

    /** "0", "+½", "−1⅓", "+7/12", "+1 7/12". */
    fun formatOffset(units: Int): String {
        if (units == 0) return "0"
        val sign = if (units > 0) "+" else "−"
        val whole = abs(units) / UNITS_PER_STOP
        val rest = abs(units) % UNITS_PER_STOP
        if (rest == 0) return "$sign$whole"
        val divisor = gcd(rest, UNITS_PER_STOP)
        val fraction = "${rest / divisor}/${UNITS_PER_STOP / divisor}"
        val glyph = GLYPHS[fraction]
        return when {
            whole == 0 -> sign + (glyph ?: fraction)
            glyph != null -> "$sign$whole$glyph"
            else -> "$sign$whole $fraction"
        }
    }

    /** "+½ STOP", "+1½ STOPS", "0 STOPS". */
    fun formatStops(units: Int): String {
        val singular = units != 0 && abs(units) <= UNITS_PER_STOP
        return formatOffset(units) + if (singular) " STOP" else " STOPS"
    }

    private fun gcd(a: Int, b: Int): Int = if (b == 0) a else gcd(b, a % b)

    private val GLYPHS = mapOf(
        "1/2" to "½", "1/3" to "⅓", "2/3" to "⅔", "1/4" to "¼", "3/4" to "¾",
        "1/6" to "⅙", "5/6" to "⅚", "1/8" to "⅛", "3/8" to "⅜", "5/8" to "⅝", "7/8" to "⅞",
    )
}

enum class StopStep(val units: Int, val label: String) {
    FULL(24, "1"),
    HALF(12, "½"),
    THIRD(8, "⅓"),
    QUARTER(6, "¼"),
    EIGHTH(3, "⅛"),
}
