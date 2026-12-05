package app.borrowedlight.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import app.borrowedlight.engine.Puzzle
import app.borrowedlight.game.Progress

sealed interface Screen {
    data object Home : Screen
    data object LevelSelect : Screen
    data class Play(val level: Int) : Screen
    data object Daily : Screen
    data object Workshop : Screen
    data class PlayCustom(val puzzle: Puzzle) : Screen
    data object Settings : Screen
}

@Composable
fun App() {
    val progress = remember { Progress() }
    var screen by remember { mutableStateOf<Screen>(Screen.Home) }
    // The workshop keeps its draft while the player tries it out.
    val workshop = remember { WorkshopState() }
    val colors = if (progress.highContrast) HighContrastStreet else NormalStreet

    BorrowedLightTheme(colors) {
        Box(Modifier.fillMaxSize().background(colors.night).safeDrawingPadding()) {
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
