package cz.kubav.darkroomtimer.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight

/** The only four colors allowed anywhere in the app. */
object Darkroom {
    val Black = Color(0xFF000000)
    val Red = Color(0xFFFF0000)
    val Dim = Color(0xFF990000)
    val Dark = Color(0xFF550000)

    val Text = TextStyle(
        color = Red,
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontFeatureSettings = "tnum",
    )
}
