package cz.kubav.darkroomtimer.core

import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

enum class StopOutcome(val text: String) {
    /** Still on screen, or the app ended before the plug answered. */
    OPEN("NOT CONFIRMED"),
    CONFIRMED("OFF CONFIRMED"),

    /** Left with LIGHT IS OFF; the plug has not answered yet. */
    LEFT("LIGHT IS OFF, NOT CONFIRMED"),
    LEFT_CONFIRMED("LIGHT IS OFF, THEN CONFIRMED"),
    PLUG_CHANGED("LIGHT IS OFF, PLUG CHANGED"),
}

/** One STOP FAILED screen, for the diagnostics. */
@Serializable
data class StopFailure(
    val atMs: Long,
    val screen: String,
    val retries: Int,
    val outcome: StopOutcome,
) {
    companion object {
        private const val KEPT = 5

        /** OPEN begins a new event; everything else is news about the last one. */
        fun record(
            log: List<StopFailure>, atMs: Long, screen: String, retries: Int, outcome: StopOutcome,
        ): List<StopFailure> {
            if (outcome == StopOutcome.OPEN) {
                return (log + StopFailure(atMs, screen, retries, outcome)).takeLast(KEPT)
            }
            val last = log.lastOrNull() ?: return log
            return log.dropLast(1) + last.copy(retries = retries, outcome = outcome)
        }

        fun encode(log: List<StopFailure>): String = Json.encodeToString(log)

        fun decode(text: String): List<StopFailure> = try {
            Json.decodeFromString(text)
        } catch (_: SerializationException) {
            emptyList()
        } catch (_: IllegalArgumentException) {
            emptyList()
        }
    }
}
