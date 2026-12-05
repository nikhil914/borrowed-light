package app.borrowedlight.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/** Lanterns along a street at closing time. */
@Immutable
data class StreetColors(
    val night: Color,
    val cobblePale: Color,
    val cobbleDark: Color,
    val cobblePaleSplit: Color,
    val cobbleDarkSplit: Color,
    val lampLit: Color,
    val lampGlow: Color,
    val lampOff: Color,
    val mark: Color,
    val hint: Color,
    val preview: Color,
    val text: Color,
    val textDim: Color,
)

val NormalStreet = StreetColors(
    night = Color(0xFF0B1020),
    cobblePale = Color(0xFF1D2639),
    cobbleDark = Color(0xFF192132),
    cobblePaleSplit = Color(0xFF2C3954),
    cobbleDarkSplit = Color(0xFF131A29),
    lampLit = Color(0xFFFFC76B),
    lampGlow = Color(0xFFFF9F2E),
    lampOff = Color(0xFF65739A),
    mark = Color(0xFF8FD3FF),
    hint = Color(0xFF9BF6C8),
    preview = Color(0xFFFFE3B0),
    text = Color(0xFFEDE8DF),
    textDim = Color(0xFFA9B0C2),
)

val HighContrastStreet = NormalStreet.copy(
    night = Color(0xFF000000),
    cobblePale = Color(0xFF2A2F3A),
    cobbleDark = Color(0xFF15181F),
    cobblePaleSplit = Color(0xFF4A5368),
    cobbleDarkSplit = Color(0xFF0A0C10),
    lampLit = Color(0xFFFFE14D),
    lampGlow = Color(0xFFFFC400),
    lampOff = Color(0xFFE0E6F5),
    mark = Color(0xFF4FC3FF),
    hint = Color(0xFF3DFFA0),
    text = Color(0xFFFFFFFF),
    textDim = Color(0xFFD8DCE6),
)

val LocalStreet = staticCompositionLocalOf { NormalStreet }

@Composable
fun BorrowedLightTheme(colors: StreetColors, content: @Composable () -> Unit) {
    val scheme = darkColorScheme(
        primary = colors.lampLit,
        onPrimary = Color(0xFF2A1800),
        secondary = colors.mark,
        background = colors.night,
        onBackground = colors.text,
        surface = Color(0xFF151C2E),
        onSurface = colors.text,
        surfaceVariant = Color(0xFF1E2740),
        onSurfaceVariant = colors.textDim,
    )
    MaterialTheme(colorScheme = scheme) {
        androidx.compose.runtime.CompositionLocalProvider(LocalStreet provides colors, content = content)
    }
}
