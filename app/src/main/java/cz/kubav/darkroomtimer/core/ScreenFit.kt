package cz.kubav.darkroomtimer.core

/**
 * How the layout is fitted to a window. On tablets (at least [TABLET_DP] both ways) everything is
 * scaled by [scale]; in landscape they also get the [wide] layout.
 */
data class ScreenFit(val wide: Boolean, val scale: Float) {
    companion object {
        const val TABLET_DP = 600f

        /** The sizes the layouts are drawn for. */
        private const val WIDE_WIDTH = 1200f
        private const val WIDE_HEIGHT = 800f
        private const val TALL_WIDTH = 540f
        private const val TALL_HEIGHT = 860f

        /** [tablet] is asked of the whole window: a display cutout can leave less than 600 dp. */
        fun of(widthDp: Float, heightDp: Float, tablet: Boolean): ScreenFit = when {
            !tablet -> ScreenFit(wide = false, scale = 1f)
            widthDp > heightDp ->
                ScreenFit(wide = true, scale = minOf(widthDp / WIDE_WIDTH, heightDp / WIDE_HEIGHT))
            else -> ScreenFit(
                wide = false,
                scale = minOf(widthDp / TALL_WIDTH, heightDp / TALL_HEIGHT).coerceAtLeast(1f),
            )
        }
    }
}
