package app.borrowedlight.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import app.borrowedlight.engine.Puzzle
import app.borrowedlight.game.Progress
import app.borrowedlight.levels.Levels
import kotlinx.datetime.LocalDate

sealed interface Screen {
    data object Home : Screen
    data object LevelSelect : Screen
    data class Play(val level: Int) : Screen
    data object Daily : Screen
    data object DailyArchive : Screen
    data class DailyPast(val date: LocalDate) : Screen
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
        n == "archive" -> Screen.DailyArchive
        n == "workshop" -> Screen.Workshop
        n == "settings" -> Screen.Settings
        else -> Screen.Home
    }
}

/**
 * A back stack, so Back always returns to the screen the player came from. Platforms hook
 * their own back gesture (Android's back button, Escape on desktop and web) to [back].
 */
class Navigator(start: Screen = Screen.Home) {
    private val stack = mutableStateListOf<Screen>(Screen.Home).apply { if (start != Screen.Home) add(start) }

    /** True when the last move went deeper, used to pick the slide direction. */
    var forward = true
        private set

    val current: Screen get() = stack.last()
    val canGoBack: Boolean get() = stack.size > 1

    /** Name of the screen Back returns to, for the back button's label. */
    val backLabel: String get() = when (stack.getOrNull(stack.lastIndex - 1)) {
        Screen.LevelSelect -> "Streets"
        Screen.Workshop -> "Workshop"
        Screen.Settings -> "Settings"
        Screen.Daily -> "Tonight"
        Screen.DailyArchive -> "Past nights"
        else -> "Home"
    }

    fun push(s: Screen) {
        if (s == current) return
        forward = true
        if (s == Screen.Home) { stack.clear(); stack.add(Screen.Home) } else stack.add(s)
    }

    /** Swaps the top screen, for moves along the same level such as Next street. */
    fun replace(s: Screen) {
        forward = true
        stack[stack.lastIndex] = s
    }

    /** Returns false at the root, so the platform can leave the app. */
    fun back(): Boolean {
        if (!canGoBack) return false
        forward = false
        stack.removeAt(stack.lastIndex)
        return true
    }
}

/** Forced theme for screenshots and deep links: "dark" or "light". */
@Composable
fun App(startScreen: Screen = Screen.Home, navigator: Navigator? = null, forcedTheme: String? = null) {
    val progress = remember { Progress() }
    val nav = navigator ?: remember { Navigator(startScreen) }
    // The workshop keeps its draft while the player tries it out.
    val workshop = remember { WorkshopState() }
    val mode = forcedTheme ?: progress.themeMode
    val dark = when (mode) {
        "dark" -> true
        "light" -> false
        else -> isSystemInDarkTheme()
    }
    val colors = streetColors(dark, progress.highContrast)
    val reduced = progress.reducedMotion || systemReducedMotion()

    BorrowedLightTheme(colors, reducedMotion = reduced, textScale = progress.textScalePercent / 100f) {
        Surface(
            Modifier.fillMaxSize().onKeyEvent { ev ->
                // Escape backs out of any screen that did not use the key itself.
                if (ev.type == KeyEventType.KeyDown && ev.key == Key.Escape) nav.back() else false
            },
            color = colors.night,
            contentColor = colors.text,
        ) {
            val slide = with(LocalDensity.current) { 32.dp.roundToPx() }
            AnimatedContent(
                targetState = nav.current,
                transitionSpec = { screenTransition(reduced, nav.forward, slide) },
                contentKey = { it },
                label = "screen",
            ) { s ->
                Box(Modifier.fillMaxSize().safeDrawingPadding()) {
                    when (s) {
                        Screen.Home -> HomeScreen(progress, navigate = { nav.push(it) })
                        Screen.LevelSelect -> LevelSelectScreen(progress, onBack = { nav.back() }, onPlay = { nav.push(Screen.Play(it)) })
                        is Screen.Play -> LevelScreen(
                            level = s.level,
                            progress = progress,
                            onBack = { nav.back() },
                            backLabel = nav.backLabel,
                            onNext = { nav.replace(Screen.Play(it)) },
                            onAllStreets = { nav.push(Screen.LevelSelect) },
                        )
                        Screen.Daily -> DailyScreen(progress, onBack = { nav.back() }, onArchive = { nav.push(Screen.DailyArchive) })
                        Screen.DailyArchive -> DailyArchiveScreen(progress, onBack = { nav.back() }, backLabel = nav.backLabel, onPlay = { nav.push(Screen.DailyPast(it)) })
                        is Screen.DailyPast -> DailyScreen(progress, onBack = { nav.back() }, date = s.date, backLabel = nav.backLabel)
                        Screen.Workshop -> WorkshopScreen(
                            state = workshop,
                            progress = progress,
                            onBack = { nav.back() },
                            onPlay = { nav.push(Screen.PlayCustom(it)) },
                        )
                        is Screen.PlayCustom -> CustomScreen(s.puzzle, progress, onBack = { nav.back() })
                        Screen.Settings -> SettingsScreen(progress, onBack = { nav.back() })
                    }
                }
            }
        }
    }
}

private fun screenTransition(reduced: Boolean, forward: Boolean, slide: Int): ContentTransform {
    if (reduced) return EnterTransition.None togetherWith ExitTransition.None
    val dir = if (forward) 1 else -1
    val enter = fadeIn(tween(Motion.MEDIUM, easing = Motion.enter)) +
        slideInHorizontally(tween(Motion.MEDIUM, easing = Motion.enter)) { dir * slide }
    val exit = fadeOut(tween(Motion.SHORT, easing = Motion.exit)) +
        slideOutHorizontally(tween(Motion.SHORT, easing = Motion.exit)) { -dir * slide / 2 }
    return enter togetherWith exit
}
