package app.borrowedlight.ui

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.borrowedlight.levels.Keepsake

/**
 * Lanterns along a street at closing time. One palette per mode; every colour the UI
 * draws comes from here. Contrast targets (WCAG AA): text 4.5:1 on [night] and [surface],
 * lantern rings and marks 3:1 on the cobbles.
 */
@Immutable
data class StreetColors(
    val isDark: Boolean,
    val night: Color,
    val surface: Color,
    val surfaceRaised: Color,
    val outline: Color,
    val cobblePale: Color,
    val cobbleDark: Color,
    val cobblePaleSplit: Color,
    val cobbleDarkSplit: Color,
    val lampLit: Color,
    val lampGlow: Color,
    val lampOff: Color,
    /** Text and icons drawn on top of [lampLit]. */
    val onLit: Color,
    val mark: Color,
    val hint: Color,
    val preview: Color,
    val danger: Color,
    val text: Color,
    val textDim: Color,
)

val NightStreet = StreetColors(
    isDark = true,
    night = Color(0xFF0B1020),
    surface = Color(0xFF151C2E),
    surfaceRaised = Color(0xFF1E2740),
    outline = Color(0xFF4A5675),
    cobblePale = Color(0xFF1D2639),
    cobbleDark = Color(0xFF192132),
    cobblePaleSplit = Color(0xFF34456A),
    cobbleDarkSplit = Color(0xFF10172A),
    lampLit = Color(0xFFFFC76B),
    lampGlow = Color(0xFFFF9F2E),
    lampOff = Color(0xFF7A88B0),
    onLit = Color(0xFF2A1800),
    mark = Color(0xFF8FD3FF),
    hint = Color(0xFF9BF6C8),
    preview = Color(0xFFFFE3B0),
    danger = Color(0xFFFF9A8A),
    text = Color(0xFFEDE8DF),
    textDim = Color(0xFFA9B0C2),
)

val HighContrastNight = NightStreet.copy(
    night = Color(0xFF000000),
    surface = Color(0xFF0E1118),
    surfaceRaised = Color(0xFF1A1F2B),
    outline = Color(0xFFB8C0D4),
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

/** Dawn on the same street: paper and slate, lanterns in deep amber. */
val DayStreet = StreetColors(
    isDark = false,
    night = Color(0xFFF4EFE6),
    surface = Color(0xFFFFFFFF),
    surfaceRaised = Color(0xFFEAE3D6),
    outline = Color(0xFF8A8F9C),
    cobblePale = Color(0xFFE6DFD2),
    cobbleDark = Color(0xFFDFD7C8),
    cobblePaleSplit = Color(0xFFF7F2EA),
    cobbleDarkSplit = Color(0xFFC9BDA8),
    lampLit = Color(0xFFA65800),
    lampGlow = Color(0xFFFFB547),
    lampOff = Color(0xFF5F687C),
    onLit = Color(0xFFFFFFFF),
    mark = Color(0xFF1E6FB8),
    hint = Color(0xFF0F7A4F),
    preview = Color(0xFF9A5B00),
    danger = Color(0xFFB3261E),
    text = Color(0xFF1D2233),
    textDim = Color(0xFF535A6B),
)

val HighContrastDay = DayStreet.copy(
    night = Color(0xFFFFFFFF),
    outline = Color(0xFF3A3F4B),
    cobblePale = Color(0xFFE9E4DA),
    cobbleDark = Color(0xFFD9D1C1),
    cobbleDarkSplit = Color(0xFFB5A88F),
    lampLit = Color(0xFF8A4600),
    lampOff = Color(0xFF2E3445),
    mark = Color(0xFF0A4F8F),
    hint = Color(0xFF075C3A),
    text = Color(0xFF000000),
    textDim = Color(0xFF30343F),
)

fun streetColors(dark: Boolean, highContrast: Boolean): StreetColors = when {
    dark && highContrast -> HighContrastNight
    dark -> NightStreet
    highContrast -> HighContrastDay
    else -> DayStreet
}

/** The same street with its lanterns in a keepsake colour. High contrast keeps its own. */
fun StreetColors.withLanterns(keepsake: Keepsake?, highContrast: Boolean): StreetColors {
    if (keepsake == null || highContrast) return this
    val c = Color(if (isDark) keepsake.night else keepsake.day)
    return copy(lampLit = c, lampGlow = c)
}

/** Spacing grid: multiples of 4dp. */
object Space {
    val xs = 4.dp
    val s = 8.dp
    val m = 12.dp
    val l = 16.dp
    val xl = 24.dp
    val xxl = 32.dp

    /** Smallest size for anything tappable. */
    val touch = 48.dp
}

/** Corner radii. Tiles use a fraction of their size so they scale with the board. */
object Radius {
    val small = 8.dp
    val medium = 12.dp
    val large = 16.dp
    const val TILE_FRACTION = 0.14f
}

/**
 * Motion tokens. Everything the player triggers settles in 150–300ms with the same
 * curves; only the win celebration runs longer.
 */
object Motion {
    const val SHORT = 150
    const val MEDIUM = 220
    const val LONG = 300
    const val CELEBRATE = 800

    /** Things arriving or growing. */
    val enter: Easing = CubicBezierEasing(0.2f, 0f, 0f, 1f)

    /** Things leaving. */
    val exit: Easing = CubicBezierEasing(0.3f, 0f, 1f, 1f)

    /** Things moving from one place to another. */
    val standard: Easing = CubicBezierEasing(0.2f, 0f, 0.2f, 1f)
}

/** True when the player or the device asked for less motion. */
val LocalReducedMotion = staticCompositionLocalOf { false }

/** Colours for drawing boards, which may use a keepsake lantern colour. */
val LocalBoardStreet = staticCompositionLocalOf { NightStreet }
val LocalStreet = staticCompositionLocalOf { NightStreet }

private val TypeScale = Typography(
    displaySmall = TextStyle(fontSize = 36.sp, lineHeight = 44.sp, fontWeight = FontWeight.Bold),
    headlineSmall = TextStyle(fontSize = 24.sp, lineHeight = 32.sp, fontWeight = FontWeight.SemiBold),
    titleLarge = TextStyle(fontSize = 22.sp, lineHeight = 28.sp, fontWeight = FontWeight.SemiBold),
    titleMedium = TextStyle(fontSize = 16.sp, lineHeight = 24.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.15.sp),
    titleSmall = TextStyle(fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.1.sp),
    bodyLarge = TextStyle(fontSize = 16.sp, lineHeight = 24.sp, letterSpacing = 0.25.sp),
    bodyMedium = TextStyle(fontSize = 14.sp, lineHeight = 20.sp, letterSpacing = 0.25.sp),
    bodySmall = TextStyle(fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.3.sp),
    labelLarge = TextStyle(fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.1.sp),
    labelMedium = TextStyle(fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.4.sp),
    labelSmall = TextStyle(fontSize = 11.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.4.sp),
)

private val ShapeScale = Shapes(
    small = RoundedCornerShape(Radius.small),
    medium = RoundedCornerShape(Radius.medium),
    large = RoundedCornerShape(Radius.large),
)

@Composable
fun BorrowedLightTheme(
    colors: StreetColors,
    reducedMotion: Boolean = false,
    textScale: Float = 1f,
    boardColors: StreetColors = colors,
    content: @Composable () -> Unit,
) {
    val scheme = if (colors.isDark) {
        darkColorScheme(
            primary = colors.lampLit,
            onPrimary = colors.onLit,
            secondary = colors.mark,
            onSecondary = colors.night,
            secondaryContainer = colors.lampLit,
            onSecondaryContainer = colors.onLit,
            tertiary = colors.hint,
            background = colors.night,
            onBackground = colors.text,
            surface = colors.surface,
            onSurface = colors.text,
            surfaceVariant = colors.surfaceRaised,
            onSurfaceVariant = colors.textDim,
            surfaceContainerLowest = colors.night,
            surfaceContainerLow = colors.surface,
            surfaceContainer = colors.surface,
            surfaceContainerHigh = colors.surfaceRaised,
            surfaceContainerHighest = colors.surfaceRaised,
            outline = colors.outline,
            outlineVariant = colors.outline.copy(alpha = 0.5f),
            error = colors.danger,
        )
    } else {
        lightColorScheme(
            primary = colors.lampLit,
            onPrimary = colors.onLit,
            secondary = colors.mark,
            onSecondary = colors.surface,
            secondaryContainer = colors.lampLit,
            onSecondaryContainer = colors.onLit,
            tertiary = colors.hint,
            background = colors.night,
            onBackground = colors.text,
            surface = colors.surface,
            onSurface = colors.text,
            surfaceVariant = colors.surfaceRaised,
            onSurfaceVariant = colors.textDim,
            surfaceContainerLowest = colors.surface,
            surfaceContainerLow = colors.surface,
            surfaceContainer = colors.surface,
            surfaceContainerHigh = colors.surfaceRaised,
            surfaceContainerHighest = colors.surfaceRaised,
            outline = colors.outline,
            outlineVariant = colors.outline.copy(alpha = 0.5f),
            error = colors.danger,
        )
    }
    val density = LocalDensity.current
    MaterialTheme(colorScheme = scheme, typography = TypeScale, shapes = ShapeScale) {
        CompositionLocalProvider(
            LocalStreet provides colors,
            LocalBoardStreet provides boardColors,
            LocalReducedMotion provides reducedMotion,
            LocalDensity provides Density(density.density, density.fontScale * textScale),
            content = content,
        )
    }
}
