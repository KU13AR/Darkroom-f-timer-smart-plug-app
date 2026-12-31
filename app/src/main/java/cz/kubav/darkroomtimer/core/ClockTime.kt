package cz.kubav.darkroomtimer.core

import java.util.Locale

/** Minutes and seconds for the development timer. */
object ClockTime {
    const val MIN_SECONDS = 1
    const val MAX_SECONDS = 3600

    fun format(seconds: Int): String = String.format(Locale.ROOT, "%d:%02d", seconds / 60, seconds % 60)

    /** Typed digits read from the right, "130" is 1:30. "90" on its own is 90 seconds. */
    fun parse(digits: String): Int? {
        val seconds = digits.takeLast(2).toIntOrNull() ?: return null
        val minutes = digits.dropLast(2).ifEmpty { "0" }.toIntOrNull() ?: return null
        if (minutes > 0 && seconds > 59) return null
        return (minutes * 60 + seconds).takeIf { it in MIN_SECONDS..MAX_SECONDS }
    }

    /** One tap of − or +. From below one [step] it goes to the step itself: 0:01, 0:05, 0:10. */
    fun step(from: Int, direction: Int, step: Int): Int {
        val next = if (direction > 0 && from < step) step else from + direction * step
        return next.coerceIn(MIN_SECONDS, MAX_SECONDS)
    }

    /** What the keypad shows while typing. */
    fun typed(digits: String): String =
        if (digits.isEmpty()) "" else "${digits.dropLast(2).ifEmpty { "0" }}:${digits.takeLast(2).padStart(2, '0')}"
}
