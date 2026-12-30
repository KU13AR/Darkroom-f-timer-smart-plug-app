package cz.kubav.darkroomtimer.core

import kotlin.math.abs
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

enum class StripAnchor { CENTERED, UPWARD }

enum class StripMode {
    /** Cover-card: strip 1 gets its full target, every later firing only adds the difference. */
    CUMULATIVE,

    /** Every strip gets its full target in one firing. */
    SEPARATE,
}

@Serializable
data class StripSetup(
    val count: Int = 5,
    val step: StopStep = StopStep.HALF,
    val anchor: StripAnchor = StripAnchor.CENTERED,
    val mode: StripMode = StripMode.CUMULATIVE,
    /** Strips [linearStep] seconds apart instead of [step] stops apart. */
    val linear: Boolean = false,
    val linearStep: Double = 2.0,
    /** AUTO fires all strips in a row with [gapSeconds] of darkness for moving the card. */
    val auto: Boolean = false,
    val gapSeconds: Int = 5,
) {
    /** The strip that gets BASE, from 1. An even count has no middle: the one just after it. */
    val baseStrip: Int get() = if (anchor == StripAnchor.CENTERED) count / 2 + 1 else 1

    /** "½ STOP" or "2 s". */
    val stepLabel: String
        get() = if (linear) "${formatStep(linearStep)} s" else "${step.label} STOP"

    /** "5 STRIPS, +½ STOP". */
    val summary: String get() = "$count STRIPS, +$stepLabel"

    companion object {
        val COUNTS = 2..10
        val LINEAR_STEPS = listOf(0.5, 1.0, 2.0, 5.0)
        val GAPS = listOf(3, 5, 7, 10, 15, 30)

        /** "2" or "0.5". */
        fun formatStep(seconds: Double): String = seconds.toString().removeSuffix(".0")
    }
}

/** [label] is the distance from BASE: "+½" or "+2 s". */
data class StripRow(val label: String, val targetSeconds: Double, val firingSeconds: Double)

/** One test, frozen when it starts, so later changes of BASE cannot rewrite its results. */
@Serializable
data class StripTest(
    val baseSeconds: Double,
    val setup: StripSetup,
    /** Strips exposed with a confirmed end. */
    val fired: Int = 0,
    /** Ended before the last strip. */
    val stopped: Boolean = false,
) {
    val rows: List<StripRow> get() = rows(baseSeconds, setup)
    val complete: Boolean get() = fired >= setup.count
    val running: Boolean get() = !complete && !stopped

    /** What to do with the card before the next firing, or null for the first strip. */
    val cardHint: String?
        get() = when {
            !running || fired == 0 -> null
            setup.mode == StripMode.CUMULATIVE -> "COVER STRIP $fired"
            else -> "UNCOVER ONLY STRIP ${fired + 1}"
        }

    fun encode(): String = Json.encodeToString(serializer(), this)

    companion object {
        fun rows(baseSeconds: Double, setup: StripSetup): List<StripRow> {
            val first = 1 - setup.baseStrip
            val places = List(setup.count) { first + it }
            val targets = places.map {
                if (setup.linear) {
                    baseSeconds + it * setup.linearStep
                } else {
                    FStop.exposureSeconds(baseSeconds, it * setup.step.units)
                }
            }
            return places.indices.map { i ->
                val covered = if (setup.mode == StripMode.CUMULATIVE && i > 0) targets[i - 1] else 0.0
                StripRow(label(places[i], setup), targets[i], targets[i] - covered)
            }
        }

        /** The largest total one strip receives. */
        fun longest(baseSeconds: Double, setup: StripSetup): Double =
            rows(baseSeconds, setup).maxOf { it.targetSeconds }

        private fun label(place: Int, setup: StripSetup): String {
            if (!setup.linear) return FStop.formatOffset(place * setup.step.units)
            if (place == 0) return "0"
            val sign = if (place > 0) "+" else "−"
            return "$sign${StripSetup.formatStep(abs(place) * setup.linearStep)} s"
        }

        /** Why the test cannot be fired, or null. Checked before strip 1 wastes any paper. */
        fun problem(baseSeconds: Double, setup: StripSetup, relayOffsetMs: Int): String? {
            rows(baseSeconds, setup).forEachIndexed { i, row ->
                for (seconds in listOf(row.firingSeconds, row.targetSeconds)) {
                    val plan = ExposureTiming.plan(seconds, relayOffsetMs)
                    if (plan is ExposureTiming.Plan.Blocked) return "STRIP ${i + 1}: ${plan.reason}"
                }
            }
            return null
        }

        /**
         * Restores a saved test. An unfinished one comes back as stopped: the app died in the
         * middle, so nobody knows what the paper has received.
         */
        fun decode(text: String): StripTest? {
            val test = try {
                Json.decodeFromString(serializer(), text)
            } catch (_: SerializationException) {
                return null
            } catch (_: IllegalArgumentException) {
                return null
            }
            return when {
                test.fired == 0 -> null
                test.running -> test.copy(stopped = true)
                else -> test
            }
        }
    }
}
