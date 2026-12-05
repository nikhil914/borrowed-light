package app.borrowedlight.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import app.borrowedlight.engine.Puzzle
import app.borrowedlight.game.Progress
import app.borrowedlight.levels.Levels

sealed interface Screen {
    data object Home : Screen
    data object LevelSelect : Screen
    data class Play(val level: Int) : Screen
    data object Daily : Screen
    data object Workshop : Screen
    data class PlayCustom(val puzzle: Puzzle) : Screen
    data object Settings : Screen
}

/**
 * Opens a screen from a short name such as "street-4", "streets", "daily", "workshop" or
 * "settings". Used for deep links on the web.
 */
fun screenFromName(name: String?): Screen {
    val n = name?.trim()?.lowercase().orEmpty()
    return when {
        n.startsWith("street-") -> n.removePrefix("street-").toIntOrNull()
            ?.takeIf { it in 1..Levels.all.size }?.let { Screen.Play(it) } ?: Screen.Home
        n == "streets" -> Screen.LevelSelect
        n == "daily" -> Screen.Daily
        n == "workshop" -> Screen.Workshop
        n == "settings" -> Screen.Settings
        else -> Screen.Home
    }
}

@Composable
fun App(startScreen: Screen = Screen.Home) {
    val progress = remember { Progress() }
    var screen by remember { mutableStateOf(startScreen) }
    // The workshop keeps its draft while the player tries it out.
    val workshop = remember { WorkshopState() }
    val colors = if (progress.highContrast) HighContrastStreet else NormalStreet

    BorrowedLightTheme(colors) {
        Surface(Modifier.fillMaxSize(), color = colors.night, contentColor = colors.text) {
            Box(Modifier.fillMaxSize().safeDrawingPadding()) {
                when (val s = screen) {
                    Screen.Home -> HomeScreen(progress, navigate = { screen = it })
                    Screen.LevelSelect -> LevelSelectScreen(progress, onBack = { screen = Screen.Home }, onPlay = { screen = Screen.Play(it) })
                    is Screen.Play -> LevelScreen(
                        level = s.level,
                        progress = progress,
                        onBack = { screen = Screen.LevelSelect },
                        onNext = { screen = Screen.Play(it) },
                    )
                    Screen.Daily -> DailyScreen(progress, onBack = { screen = Screen.Home })
                    Screen.Workshop -> WorkshopScreen(
                        state = workshop,
                        onBack = { screen = Screen.Home },
                        onPlay = { screen = Screen.PlayCustom(it) },
                    )
                    is Screen.PlayCustom -> CustomScreen(s.puzzle, progress, onBack = { screen = Screen.Workshop })
                    Screen.Settings -> SettingsScreen(progress, onBack = { screen = Screen.Home })
                }
            }
        }
    }
}
