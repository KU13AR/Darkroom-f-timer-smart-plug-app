package cz.kubav.darkroomtimer.engine

import cz.kubav.darkroomtimer.plug.DeviceInfo

enum class PlugLink { CONNECTING, OK, OFFLINE, AUTH_ERROR, BAD_GEN1, NO_RELAY, AUTO_TIMER_ON }

/** Every state the enlarger can be in. Times are on the controller's monotonic clock. */
sealed interface Phase {
    data object Idle : Phase
    data class CountIn(val targetSeconds: Double, val endsAtMs: Long) : Phase

    /** Checking the plug and sending START; [sent] turns true once the ON command leaves. */
    data class Starting(val targetSeconds: Double, val sent: Boolean) : Phase
    data class Exposing(val targetSeconds: Double, val startedAtMs: Long) : Phase

    /** The countdown is over; waiting for a confirmed output == false. */
    data class Verifying(val targetSeconds: Double) : Phase
    data class FocusStarting(val sent: Boolean) : Phase
    data object Focus : Phase

    /** START or its result is in doubt: the lamp may be on. */
    data object Unknown : Phase
    data object Stopping : Phase
    data object StopFailed : Phase
}

/** A short transient message. [id] makes repeated texts distinct. */
data class Notice(val id: Long, val text: String)

data class EnlargerState(
    val phase: Phase = Phase.Idle,
    val link: PlugLink = PlugLink.CONNECTING,
    val simulated: Boolean = false,
    /** Last confirmed relay output, or null when unknown. */
    val output: Boolean? = null,
    val checkPaper: Boolean = false,
    val bulbCheck: Boolean = false,
    val verifyPlug: Boolean = false,
    /** STOP FAILED was left by hand; OFF is still being sent and nothing may be exposed. */
    val offPending: Boolean = false,
    val ledUnsupported: Boolean = false,
    /** When the plug ends the focus light by itself; meaningful only in [Phase.Focus]. */
    val focusEndsAtMs: Long = 0,
    /** What the plug said about itself on the last connection. */
    val device: DeviceInfo? = null,
    val notice: Notice? = null,
) {
    /** The main button and the trigger keys act as STOP. */
    val stoppable: Boolean
        get() = when (phase) {
            Phase.Idle, Phase.Focus -> false
            else -> true
        }

    val leftStatus: String
        get() = when (link) {
            PlugLink.CONNECTING -> "CONNECTING"
            PlugLink.OK -> if (simulated) "SIMULATED" else "PLUG OK"
            PlugLink.OFFLINE -> "PLUG OFFLINE"
            PlugLink.AUTH_ERROR -> "AUTH ERROR"
            PlugLink.BAD_GEN1 -> "BAD GEN1"
            PlugLink.NO_RELAY -> "NO RELAY"
            PlugLink.AUTO_TIMER_ON -> "AUTO TIMER ON"
        }

    val rightStatus: String
        get() = when {
            phase == Phase.StopFailed -> "STOP FAILED"
            checkPaper -> "CHECK PAPER"
            verifyPlug || phase == Phase.Unknown -> "VERIFY PLUG"
            bulbCheck -> "BULB CHECK"
            output == true -> "ENLARGER ON"
            output == false -> "ENLARGER OFF"
            else -> "VERIFY PLUG"
        }
}

enum class Cue { COUNT_IN, START, TICK, END, DEV_HALF, DEV_MINUTE, DEV_ROUND, DEV_END }

/** Plug settings the user wants enforced on every connection. */
data class PlugPreferences(val ledOn: Boolean = true, val initialStateOff: Boolean = false)

/** How one [EnlargerController.start] ended, seen from the paper. */
enum class ExposureResult {
    /** The end was confirmed by the plug and nothing was suspicious. */
    COMPLETED,

    /** The lamp never came on. */
    NOT_STARTED,
    STOPPED,

    /** CHECK PAPER: the exposure cannot be trusted. */
    DOUBTFUL,
}
