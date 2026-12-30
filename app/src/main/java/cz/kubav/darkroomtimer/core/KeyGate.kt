package cz.kubav.darkroomtimer.core

enum class KeyKind { TRIGGER, VOLUME, OTHER }

/** Decides what a hardware key does: held keys fire once, volume keys never reach the system. */
class KeyGate(private val debounceMs: Long = 300) {
    /** [release]: a key that can trigger went up. */
    data class Decision(val consume: Boolean, val trigger: Boolean, val release: Boolean = false)

    private var lastTriggerMs: Long? = null

    fun onKey(
        kind: KeyKind,
        isDown: Boolean,
        repeatCount: Int,
        nowMs: Long,
        triggersEnabled: Boolean,
        volumeKeysTrigger: Boolean,
    ): Decision {
        if (kind == KeyKind.OTHER) return Decision(consume = false, trigger = false)
        val mapped = kind == KeyKind.TRIGGER || volumeKeysTrigger
        val last = lastTriggerMs
        val settled = last == null || nowMs - last >= debounceMs
        val fire = mapped && isDown && repeatCount == 0 && triggersEnabled && settled
        if (fire) lastTriggerMs = nowMs
        return Decision(consume = true, trigger = fire, release = mapped && !isDown)
    }
}
