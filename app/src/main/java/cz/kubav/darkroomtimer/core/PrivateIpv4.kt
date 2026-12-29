package cz.kubav.darkroomtimer.core

/** Strict dotted-quad parsing. Hostnames, ports and public addresses never pass. */
object PrivateIpv4 {
    fun parse(text: String): List<Int>? {
        val parts = text.split('.')
        if (parts.size != 4) return null
        return parts.map { part ->
            if (part.isEmpty() || part.length > 3 || part.any { it !in '0'..'9' }) return null
            if (part.length > 1 && part[0] == '0') return null
            part.toInt().takeIf { it <= 255 } ?: return null
        }
    }

    fun isAllowed(text: String, allowLoopback: Boolean = false): Boolean {
        val (a, b, c, d) = parse(text) ?: return false
        return when {
            a == 10 -> true
            a == 192 && b == 168 -> true
            a == 172 && b in 16..31 -> true
            allowLoopback -> a == 127 && b == 0 && c == 0 && d == 1
            else -> false
        }
    }
}
