package cz.kubav.darkroomtimer.core

import java.util.Locale
import kotlin.math.abs
import kotlin.math.log2
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

/** Size of the picture on the film, in mm. */
enum class Negative(val label: String, val short: Double, val long: Double) {
    MM35("35 MM", 24.0, 36.0),
    F645("6×4.5", 41.5, 56.0),
    F66("6×6", 56.0, 56.0),
    F67("6×7", 56.0, 70.0),
    F69("6×9", 56.0, 84.0),
}

enum class LengthUnit(val label: String, val mm: Double, val min: Double, val max: Double) {
    CM("CM", 10.0, 5.0, 150.0),
    IN("IN", 25.4, 2.0, 60.0);

    /** "RANGE 5–150 cm" and the like need the small letters. */
    val small: String get() = label.lowercase(Locale.ROOT)

    val papers: List<PrintSize.Paper>
        get() = when (this) {
            CM -> listOf(10 to 15, 13 to 18, 18 to 24, 20 to 25, 24 to 30, 30 to 40, 40 to 50, 50 to 60)
                .map { (a, b) -> PrintSize.Paper(this, a.toDouble(), b.toDouble()) }
            IN -> listOf(4.0 to 6.0, 5.0 to 7.0, 8.0 to 10.0, 9.5 to 12.0, 11.0 to 14.0, 12.0 to 16.0, 16.0 to 20.0, 20.0 to 24.0)
                .map { (a, b) -> PrintSize.Paper(this, a, b) }
        }

    fun accepts(value: Double): Boolean = value in min..max

    /** "18", "29.7", in inches "9½". */
    fun format(value: Double): String {
        val whole = value.toInt()
        return when {
            value == whole.toDouble() -> "$whole"
            this == IN && value == whole + 0.5 -> "$whole½"
            else -> String.format(Locale.ROOT, "%.1f", value)
        }
    }
}

/** How large the whole negative is projected. */
sealed interface PrintSize {
    val unit: LengthUnit
    val label: String

    fun magnification(negative: Negative): Double

    /** The whole negative fits on the paper; it does not matter which side comes first. */
    data class Paper(override val unit: LengthUnit, val width: Double, val height: Double) : PrintSize {
        val sides: String get() = "${unit.format(width)}×${unit.format(height)}"
        override val label: String get() = "$sides ${unit.label}"

        override fun magnification(negative: Negative): Double = min(
            min(width, height) * unit.mm / negative.short,
            max(width, height) * unit.mm / negative.long,
        )
    }

    /** Only a part of the negative is on the paper: [longSide] is that of the whole projected image. */
    data class Crop(override val unit: LengthUnit, val longSide: Double) : PrintSize {
        override val label: String get() = "CROP ${unit.format(longSide)} ${unit.label}"

        override fun magnification(negative: Negative): Double = longSide * unit.mm / negative.long
    }
}

/**
 * The time of a print of another size or aperture. An estimate: exposure grows with the square of the
 * working f-number, N * (1 + m). See docs/NEW-SIZE.md.
 */
data class NewSize(
    val oldSeconds: Double = 10.0,
    val negative: Negative = Negative.MM35,
    val old: PrintSize = PrintSize.Paper(LengthUnit.CM, 18.0, 24.0),
    val new: PrintSize = PrintSize.Paper(LengthUnit.CM, 30.0, 40.0),
    /** Index into [APERTURES]. */
    val oldAperture: Int = DEFAULT_APERTURE,
    val newAperture: Int = DEFAULT_APERTURE,
) {
    /** Change of the exposure in stops. */
    val stops: Double
        get() = 2 * log2((new.magnification(negative) + 1) / (old.magnification(negative) + 1)) +
            (newAperture - oldAperture)

    val seconds: Double get() = oldSeconds * 2.0.pow(stops)

    /** To the nearest third, such as "+1⅓ STOP". Never "0" while the time changes. */
    val stopsLabel: String
        get() {
            val thirds = (stops * 3).roundToInt()
            if (thirds == 0 && abs(stops) > 0.01) return "LESS THAN ⅓ STOP"
            return FStop.formatOffset(thirds * FStop.UNITS_PER_STOP / 3) + " STOP"
        }

    /** Why the new time cannot be used, or null. */
    fun problem(linear: Boolean): String? {
        val high = ExposureTiming.maxBase(linear)
        return when {
            !ExposureTiming.reachesMinimum(ExposureTiming.round2(seconds)) ->
                "TOO SHORT\nMIN ${ExposureTiming.MIN_BASE_SECONDS} s"
            ExposureTiming.round2(seconds) > high -> "TOO LONG\nMAX ${high.toInt()} s"
            else -> null
        }
    }

    /** Most people keep the aperture, so the new print follows the old one, but not the other way. */
    fun withAperture(ofOld: Boolean, direction: Int): NewSize {
        val index = ((if (ofOld) oldAperture else newAperture) + direction).coerceIn(APERTURES.indices)
        return if (ofOld) copy(oldAperture = index, newAperture = index) else copy(newAperture = index)
    }

    fun size(ofOld: Boolean): PrintSize = if (ofOld) old else new

    fun withSize(ofOld: Boolean, size: PrintSize): NewSize = if (ofOld) copy(old = size) else copy(new = size)

    companion object {
        /** Full stops. */
        val APERTURES = listOf("2.8", "4", "5.6", "8", "11", "16", "22")
        const val DEFAULT_APERTURE = 3
    }
}

/** What is kept when the app is closed. */
@Serializable
data class NewSizeMemory(
    val negative: Negative = Negative.MM35,
    val unit: LengthUnit = LengthUnit.CM,
    /** Own paper sizes, one for each unit. */
    val ownCm: List<Double>? = null,
    val ownIn: List<Double>? = null,
) {
    fun own(unit: LengthUnit): PrintSize.Paper? =
        (if (unit == LengthUnit.CM) ownCm else ownIn)
            ?.takeIf { it.size == 2 && it.all(unit::accepts) }
            ?.let { (width, height) -> PrintSize.Paper(unit, width, height) }

    fun withOwn(paper: PrintSize.Paper): NewSizeMemory {
        val sides = listOf(paper.width, paper.height)
        return if (paper.unit == LengthUnit.CM) copy(ownCm = sides) else copy(ownIn = sides)
    }

    fun encode(): String = Json.encodeToString(serializer(), this)

    companion object {
        fun decode(text: String): NewSizeMemory? = try {
            Json.decodeFromString(serializer(), text)
        } catch (_: SerializationException) {
            null
        } catch (_: IllegalArgumentException) {
            null
        }
    }
}
