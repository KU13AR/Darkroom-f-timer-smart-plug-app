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
    /** LINEAR only: the step equals BASE and [linearStep] waits. Off here, so older saved tests keep their step. */
    val stepIsBase: Boolean = false,
    /** AUTO fires all strips in a row with [gapSeconds] of darkness for moving the card. */
    val auto: Boolean = false,
    val gapSeconds: Int = 5,
) {
    /** The strip next to STRIP 1 in BASE IS. An even count has no middle: the one just after it. */
    val middleStrip: Int get() = count / 2 + 1

    /** Seconds between two strips of a LINEAR test. */
    fun stepSeconds(baseSeconds: Double): Double = if (stepIsBase) baseSeconds else linearStep

    /** False when seconds are too far apart to go below BASE. Stops are never moved. */
    fun middleFits(baseSeconds: Double): Boolean = !linear ||
        ExposureTiming.reachesMinimum(baseSeconds - (middleStrip - 1) * stepSeconds(baseSeconds))

    /** The strip that gets BASE, from 1. [anchor] stays stored while the middle does not fit. */
    fun baseStrip(baseSeconds: Double): Int =
        if (anchor == StripAnchor.CENTERED && middleFits(baseSeconds)) middleStrip else 1

    /** "½ STOP" or "2 s". */
    fun stepLabel(baseSeconds: Double): String =
        if (linear) "${formatStep(stepSeconds(baseSeconds))} s" else "${step.label} STOP"

    /** "5 STRIPS, +½ STOP". */
    fun summary(baseSeconds: Double): String = "$count STRIPS, +${stepLabel(baseSeconds)}"

    /** Reads the stored step. An install from before BASE keeps its seconds, a new one starts with BASE. */
    fun withStoredStep(seconds: Double?, isBase: Boolean?): StripSetup = copy(
        linearStep = seconds?.takeIf { it in MIN_LINEAR_STEP..MAX_LINEAR_STEP } ?: linearStep,
        stepIsBase = isBase ?: (seconds == null),
    )

    companion object {
        val COUNTS = 2..10
        /** A CUMULATIVE strip is lit for one step, so a shorter one could never be fired. */
        const val MIN_LINEAR_STEP = ExposureTiming.MIN_TARGET_SECONDS
        const val MAX_LINEAR_STEP = 60.0
        val GAPS = listOf(3, 5, 7, 10, 15, 30)

        /** "2", "0.5" or "3.25". */
        fun formatStep(seconds: Double): String = ExposureTiming.round2(seconds).toString().removeSuffix(".0")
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
            val first = 1 - setup.baseStrip(baseSeconds)
            val places = List(setup.count) { first + it }
            val targets = places.map {
                if (setup.linear) {
                    baseSeconds + it * setup.stepSeconds(baseSeconds)
                } else {
                    FStop.exposureSeconds(baseSeconds, it * setup.step.units)
                }
            }
            return places.indices.map { i ->
                val covered = if (setup.mode == StripMode.CUMULATIVE && i > 0) targets[i - 1] else 0.0
                StripRow(label(places[i], baseSeconds, setup), targets[i], targets[i] - covered)
            }
        }

        /** The largest total one strip receives. */
        fun longest(baseSeconds: Double, setup: StripSetup): Double =
            rows(baseSeconds, setup).maxOf { it.targetSeconds }

        private fun label(place: Int, baseSeconds: Double, setup: StripSetup): String {
            if (!setup.linear) return FStop.formatOffset(place * setup.step.units)
            if (place == 0) return "0"
            val sign = if (place > 0) "+" else "−"
            return "$sign${StripSetup.formatStep(abs(place) * setup.stepSeconds(baseSeconds))} s"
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
