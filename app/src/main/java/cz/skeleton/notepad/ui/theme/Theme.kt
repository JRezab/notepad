package cz.skeleton.notepad.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Nothing paleta: čistá černá, bílá, signální červená, dot-matrix akcenty.
val NothingRed = Color(0xFFD71921)
val NothingBlack = Color(0xFF000000)
val NothingCard = Color(0xFF141414)
val NothingCardHigh = Color(0xFF1C1C1C)
val NothingGray = Color(0xFF9A9A9A)
val NothingGrayDim = Color(0xFF5A5A5A)
val NothingLine = Color(0xFF2A2A2A)

private val DarkScheme = darkColorScheme(
    primary = NothingRed,
    onPrimary = Color.White,
    secondary = NothingGray,
    onSecondary = Color.Black,
    background = NothingBlack,
    onBackground = Color.White,
    surface = NothingBlack,
    onSurface = Color.White,
    surfaceVariant = NothingCard,
    onSurfaceVariant = NothingGray,
    surfaceContainer = NothingCardHigh,
    surfaceContainerHigh = NothingCardHigh,
    outline = NothingLine,
    error = NothingRed,
)

@Composable
fun NotepadTheme(content: @Composable () -> Unit) {
    // Nothing styl je monochromně tmavý — světlé téma záměrně neexistuje.
    MaterialTheme(colorScheme = DarkScheme, content = content)
}
