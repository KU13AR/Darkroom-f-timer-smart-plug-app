package cz.kubav.darkroomtimer.plug

data class DeviceInfo(
    val gen: Int,
    val authEnabled: Boolean,
    val model: String? = null,
    val firmware: String? = null,
)

data class SwitchStatus(
    val output: Boolean,
    /** Watts; null when the plug does not report it. */
    val apower: Double? = null,
    /** Echo of the requested toggle_after while a timer runs. Not a measurement of light. */
    val timerDuration: Double? = null,
)

data class SwitchConfig(val autoOn: Boolean, val autoOff: Boolean, val initialState: String?)

enum class PlugError {
    /** The connection was never opened, so no command reached the plug. */
    NOT_SENT,
    /** Timeout or broken connection: the command may have been executed. */
    NO_RESPONSE,
    AUTH,
    UNSUPPORTED,
    BAD_RESPONSE,
}

class PlugException(val error: PlugError, message: String, cause: Throwable? = null) :
    Exception(message, cause)

/** All calls throw [PlugException] on failure and abort the request when cancelled. */
interface EnlargerPlugClient {
    val simulated: Boolean

    suspend fun deviceInfo(): DeviceInfo

    /** Returns was_on. Implementations must never retry this. */
    suspend fun switchOn(toggleAfterSeconds: Double): Boolean

    /** [urgent] uses the short STOP timeout. */
    suspend fun switchOff(urgent: Boolean = true)

    /** [urgent] uses the short STOP timeout. */
    suspend fun status(urgent: Boolean = false): SwitchStatus

    suspend fun config(): SwitchConfig
    suspend fun disableAutoTimers()
    suspend fun setInitialStateOff()

    /** Dim red whether the relay is on or off, or dark. False if the plug has no controllable LED. */
    suspend fun setLed(on: Boolean): Boolean
}
