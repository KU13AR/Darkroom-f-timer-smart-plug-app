package cz.kubav.darkroomtimer.core

/** The last real plug that answered; never a simulated one. */
data class SeenPlug(val model: String?, val firmware: String?, val lastSeenMs: Long)

/** The text for a bug report. No IP address and no Wi-Fi name; anything missing is UNKNOWN. */
object Diagnostics {
    fun text(
        appVersion: String?,
        phone: String?,
        android: String?,
        plug: SeenPlug?,
        plugStatus: String,
        /** Already formatted; null when no plug has ever answered. */
        lastSeen: String?,
        relayOffsetMs: Int,
        stopFailures: List<StopFailure> = emptyList(),
        formatTime: (Long) -> String = Long::toString,
    ): String = listOf(
        "Darkroom Timer ${known(appVersion)}",
        "Phone: ${known(phone)}",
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

    private fun known(value: String?) = value?.trim()?.ifEmpty { null } ?: "UNKNOWN"
}
