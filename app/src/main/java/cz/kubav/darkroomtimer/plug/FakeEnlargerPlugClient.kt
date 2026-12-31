package cz.kubav.darkroomtimer.plug

import kotlinx.coroutines.delay

/** Simulated relay with the same flip-back timer as the plug. */
class FakeEnlargerPlugClient(
    private val clock: () -> Long,
    var latencyMs: Long = 40,
) : EnlargerPlugClient {
    override val simulated = true

    /** Failure switches, used by tests. */
    var offline = false
    var loseNextOnResponse = false
    var loseOffResponses = false
    var ignoreToggleAfter = false
    var gen = 3
    var authEnabled = false
    var hasRelay = true
    var autoOn = false
    var autoOff = false
    var initialState = "restore_last"
    var ledSupported = true
    var ledOn: Boolean? = null
    var lampWatts: Double? = 148.0
    var forcedWasOn = false
    var echoOverride: Double? = null

    val commands = mutableListOf<String>()

    private var on = false
    private var offAtMs: Long? = null
    private var duration: Double? = null

    val lampOn: Boolean
        get() {
            val end = offAtMs
            if (on && end != null && clock() >= end) turnOff()
            return on
        }

    fun forceOn() {
        on = true
        offAtMs = null
        duration = null
    }

    private fun turnOff() {
        on = false
        offAtMs = null
        duration = null
    }

    private suspend fun travel() {
        delay(latencyMs)
        if (offline) throw PlugException(PlugError.NO_RESPONSE, "simulated offline")
    }

    override suspend fun deviceInfo(): DeviceInfo {
        travel()
        return DeviceInfo(gen, authEnabled)
    }

    override suspend fun switchOn(toggleAfterSeconds: Double): Boolean {
        commands += "ON $toggleAfterSeconds"
        travel()
        val wasOn = lampOn || forcedWasOn
        on = true
        duration = toggleAfterSeconds.takeUnless { ignoreToggleAfter }
        offAtMs = duration?.let { clock() + (it * 1000).toLong() }
        if (loseNextOnResponse) {
            loseNextOnResponse = false
            delay(3000)
            throw PlugException(PlugError.NO_RESPONSE, "simulated lost response")
        }
        return wasOn
    }

    override suspend fun switchOff(urgent: Boolean) {
        commands += "OFF"
        travel()
        turnOff()
        if (loseOffResponses) throw PlugException(PlugError.NO_RESPONSE, "simulated lost response")
    }

    override suspend fun status(urgent: Boolean): SwitchStatus {
        travel()
        val output = lampOn
        return SwitchStatus(
            output = output,
            apower = if (output) lampWatts else lampWatts?.let { 0.0 },
            timerDuration = duration?.let { echoOverride ?: it },
        )
    }

    override suspend fun config(): SwitchConfig {
        travel()
        if (!hasRelay) throw PlugException(PlugError.UNSUPPORTED, "simulated meter")
        return SwitchConfig(autoOn, autoOff, initialState)
    }

    override suspend fun disableAutoTimers() {
        travel()
        autoOn = false
        autoOff = false
    }

    override suspend fun setInitialStateOff() {
        travel()
        initialState = "off"
    }

    override suspend fun setLed(on: Boolean): Boolean {
        travel()
        if (ledSupported) ledOn = on
        return ledSupported
    }
}
