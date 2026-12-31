package cz.kubav.darkroomtimer.core

import java.math.BigDecimal
import java.math.RoundingMode
import java.util.Locale
import kotlin.math.abs

object ExposureTiming {
    const val MIN_TARGET_SECONDS = 0.3
    const val MIN_SENT_SECONDS = 0.1
    const val MAX_TARGET_SECONDS = 900.0
    const val MIN_BASE_SECONDS = 0.3
    const val MAX_BASE_SECONDS = 600.0
    const val MAX_RELAY_OFFSET_MS = 500

    private const val EPSILON = 1e-9

    sealed interface Plan {
        data class Ready(val targetSeconds: Double, val sentSeconds: Double) : Plan
        data class Blocked(val reason: String) : Plan
    }

    /** Highest time that can be entered; f-stop mode keeps room for the offset. */
    fun maxBase(linear: Boolean): Double = if (linear) MAX_TARGET_SECONDS else MAX_BASE_SECONDS

    fun reachesMinimum(seconds: Double): Boolean = seconds >= MIN_TARGET_SECONDS - EPSILON

    /** Applies the relay offset once. Call exactly once per lamp firing. */
    fun plan(targetSeconds: Double, relayOffsetMs: Int): Plan {
        if (!targetSeconds.isFinite() || !reachesMinimum(targetSeconds)) {
            return Plan.Blocked("TOO SHORT · MIN ${formatSeconds(MIN_TARGET_SECONDS)} s")
        }
        if (targetSeconds > MAX_TARGET_SECONDS + EPSILON) {
            return Plan.Blocked("TOO LONG · MAX ${formatSeconds(MAX_TARGET_SECONDS)} s")
        }
        val sent = round2(targetSeconds + relayOffsetMs / 1000.0)
        if (sent < MIN_SENT_SECONDS - EPSILON) {
            return Plan.Blocked("TOO SHORT WITH RELAY OFFSET")
        }
        return Plan.Ready(targetSeconds, sent)
    }

    /**
     * The time one f-stop step away from BASE plus offset, or null when it is not allowed.
     * [movesBase]: the step changes BASE itself, which has its own limit.
     */
    fun stepped(baseSeconds: Double, offsetUnits: Int, stepUnits: Int, movesBase: Boolean = false): Double? {
        val units = offsetUnits + stepUnits
        if (!movesBase && abs(units) > FStop.MAX_OFFSET_UNITS) return null
        val seconds = FStop.exposureSeconds(baseSeconds, units)
        if (movesBase && seconds > maxBase(linear = false)) return null
        return seconds.takeIf { plan(it, 0) is Plan.Ready }
    }

    fun round2(value: Double): Double =
        BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP).toDouble()

    /** Two decimals below 1.0 s, otherwise one. Always a decimal point. */
    fun formatSeconds(seconds: Double): String {
        val value = seconds.coerceAtLeast(0.0)
        return if (round2(value) < 1.0) {
            String.format(Locale.ROOT, "%.2f", value)
        } else {
            String.format(Locale.ROOT, "%.1f", value)
        }
    }
}
