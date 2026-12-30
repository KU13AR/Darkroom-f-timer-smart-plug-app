package cz.kubav.darkroomtimer.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight

/** The only five colors allowed anywhere in the app. */
object Darkroom {
    val Black = Color(0xFF000000)
    val Red = Color(0xFFFF0000)

    /** Secondary text and outlines. */
    val Dim = Color(0xFFC00000)

    /** Disabled controls. */
    val Off = Color(0xFF800000)

    /** Never for text: pressed state, thin lines and the DEV dial. */
    val Dark = Color(0xFF550000)

    val Text = TextStyle(
        color = Red,
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontFeatureSettings = "tnum",
    )
}
