package com.chesssolver.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.chesssolver.app.R

enum class BoardTheme(
    val key: String,
    val light: Color,
    val dark: Color,
    val labelRes: Int
) {
    GREEN("green", Color(0xFFEBECD0), Color(0xFF739552), R.string.board_green),
    BROWN("brown", Color(0xFFF0D9B5), Color(0xFFB58863), R.string.board_brown),
    BLUE("blue", Color(0xFFDEE3E6), Color(0xFF8CA2AD), R.string.board_blue);

    companion object {
        fun fromKey(key: String): BoardTheme = entries.firstOrNull { it.key == key } ?: GREEN
    }
}

private val DarkColors = darkColorScheme(
    primary = Color(0xFFE0B25C),
    onPrimary = Color(0xFF2B1F08),
    primaryContainer = Color(0xFF4A3817),
    onPrimaryContainer = Color(0xFFFFDFA6),
    secondary = Color(0xFF9CBF95),
    onSecondary = Color(0xFF123018),
    secondaryContainer = Color(0xFF2C4630),
    onSecondaryContainer = Color(0xFFC7E8C0),
    background = Color(0xFF131210),
    onBackground = Color(0xFFF2EEE6),
    surface = Color(0xFF1D1B18),
    onSurface = Color(0xFFF2EEE6),
    surfaceVariant = Color(0xFF2A2723),
    onSurfaceVariant = Color(0xFFC2BBAF),
    outline = Color(0xFF5A544B),
    error = Color(0xFFF2B8B5),
    onError = Color(0xFF601410)
)

private val LightColors = lightColorScheme(
    primary = Color(0xFF7A5310),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFE3AE),
    onPrimaryContainer = Color(0xFF2A1C00),
    secondary = Color(0xFF426B48),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFC5EBC8),
    onSecondaryContainer = Color(0xFF0B2410),
    background = Color(0xFFF7F2E8),
    onBackground = Color(0xFF1F1C17),
    surface = Color(0xFFFFFDF8),
    onSurface = Color(0xFF1F1C17),
    surfaceVariant = Color(0xFFECE4D6),
    onSurfaceVariant = Color(0xFF544E43),
    outline = Color(0xFF8A8274),
    error = Color(0xFFBA1A1A),
    onError = Color.White
)

private val ChessTypography = Typography(
    headlineMedium = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 34.sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.Bold,
        fontSize = 21.sp,
        lineHeight = 27.sp
    ),
    titleMedium = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    labelLarge = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 18.sp
    )
)

val LocalReducedMotion = staticCompositionLocalOf { false }

@Composable
fun ChessSolverTheme(theme: String, reducedMotion: Boolean, content: @Composable () -> Unit) {
    val dark = when (theme) {
        "dark" -> true
        "light" -> false
        else -> isSystemInDarkTheme()
    }
    MaterialTheme(
        colorScheme = if (dark) DarkColors else LightColors,
        typography = ChessTypography
    ) {
        CompositionLocalProvider(LocalReducedMotion provides reducedMotion) {
            content()
        }
    }
}
