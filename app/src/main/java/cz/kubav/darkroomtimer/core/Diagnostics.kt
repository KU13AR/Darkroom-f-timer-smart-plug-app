package cz.kubav.darkroomtimer.core

/** The last real plug that answered; never a simulated one. */
data class SeenPlug(val model: String?, val firmware: String?, val lastSeenMs: Long)

/** The text for a bug report. No IP address and no Wi-Fi name; anything missing is UNKNOWN. */
object Diagnostics {
    fun text(
        appVersion: String?,
        device: String?,
        android: String?,
        plug: SeenPlug?,
        plugStatus: String,
        /** Already formatted; null when no plug has ever answered. */
        lastSeen: String?,
        relayOffsetMs: Int,
        stopFailures: List<StopFailure> = emptyList(),
        formatTime: (Long) -> String = Long::toString,
    ): String = listOf(
        "RedStop ${known(appVersion)}",
        "Device: ${known(device)}",
        "Android: ${known(android)}",
        "Plug model: ${known(plug?.model)}",
        "Plug firmware: ${known(plug?.firmware)}",
        "Plug status: ${known(plugStatus)}",
        "Plug last seen: ${known(lastSeen)}",
        "Relay offset: $relayOffsetMs ms",
        "STOP FAILED: ${if (stopFailures.isEmpty()) "NONE" else "LAST ${stopFailures.size}"}",
    ).plus(
        stopFailures.map {
            "${formatTime(it.atMs)} ${it.screen}, ${it.retries} RETRIES, ${it.outcome.text}"
        },
    ).joinToString("\n")

    /** Many makers repeat their name in the model: "LENOVO" and "Lenovo TB128XU". */
    fun device(maker: String, model: String): String =
        if (model.startsWith(maker, ignoreCase = true)) model else "$maker $model"

    private fun known(value: String?) = value?.trim()?.ifEmpty { null } ?: "UNKNOWN"
}
