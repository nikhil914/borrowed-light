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
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Alignment
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import app.borrowedlight.levels.Keepsakes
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
    data object Learn : Screen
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
        n == "learn" -> Screen.Learn
        else -> Screen.Home
    }
}

/**
 * A back stack, so Back always returns to the screen the player came from. Platforms hook
 * their own back gesture (Android's back button, Escape on desktop and web) to [back].
 */
class Navigator(start: Screen = Screen.Home, private val onExit: (() -> Unit)? = null) {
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

    enum class Ask { LeaveStreet, ExitApp }

    /** The "are you sure" question on screen, if any. */
    var asking by mutableStateOf<Ask?>(null)
        private set

    /**
     * Set by the play screen while its street is unsolved, so a stray back gesture
     * asks first. Holds the owner, because the old and new screens overlap while they
     * animate.
     */
    var guard by mutableStateOf<Any?>(null)

    /** Whether leaving the current street drops its taps (workshop streets are not saved). */
    val leaveLosesTaps: Boolean get() = current is Screen.PlayCustom

    /**
     * The device back button or gesture, and Escape. Asks before leaving an unsolved
     * street, and before leaving the app from Home when the platform can exit.
     * Returns false when nothing was done with it.
     */
    fun systemBack(): Boolean {
        if (asking != null) { asking = null; return true }
        if (guard != null && isPlaying(current)) { asking = Ask.LeaveStreet; return true }
        if (back()) return true
        if (onExit == null) return false
        asking = Ask.ExitApp
        return true
    }

    fun answer(yes: Boolean) {
        val a = asking ?: return
        asking = null
        if (!yes) return
        when (a) {
            Ask.LeaveStreet -> { guard = null; back() }
            Ask.ExitApp -> onExit?.invoke()
        }
    }

    private fun isPlaying(s: Screen) = s is Screen.Play || s is Screen.PlayCustom || s == Screen.Daily || s is Screen.DailyPast
}

/** The app's navigator, for screens that need to tell it about unsaved play. */
val LocalNavigator = staticCompositionLocalOf<Navigator?> { null }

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
    val boardColors = colors.withLanterns(Keepsakes.byId(progress.lanternId), progress.highContrast)
    val reduced = progress.reducedMotion || systemReducedMotion()

    BorrowedLightTheme(colors, reducedMotion = reduced, textScale = progress.textScalePercent / 100f, boardColors = boardColors) {
        Surface(
            Modifier.fillMaxSize().onKeyEvent { ev ->
                // Escape backs out of any screen that did not use the key itself.
                if (ev.type == KeyEventType.KeyDown && ev.key == Key.Escape) nav.systemBack() else false
            },
            color = colors.night,
            contentColor = colors.text,
        ) {
            val slide = with(LocalDensity.current) { 32.dp.roundToPx() }
            CompositionLocalProvider(LocalNavigator provides nav) { AnimatedContent(
                targetState = nav.current,
                transitionSpec = { screenTransition(reduced, nav.forward, slide) },
                contentKey = { it },
                label = "screen",
            ) { s ->
                Box(Modifier.fillMaxSize().safeDrawingPadding()) {
                    when (s) {
                        Screen.Home -> HomeScreen(progress, navigate = { nav.push(it) })
                        Screen.Learn -> LearnScreen(
                            progress = progress,
                            onBack = { nav.back() },
                            onDone = { progress.learned = true; nav.replace(Screen.Play(progress.resumeLevel())) },
                        )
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
                        is Screen.DailyPast -> DailyScreen(progress, onBack = { nav.back() }, pastDate = s.date, backLabel = nav.backLabel)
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
            } }
            nav.asking?.let { BackQuestion(it, nav.leaveLosesTaps, onAnswer = { yes -> nav.answer(yes) }) }
            var updateLater by remember { mutableStateOf(false) }
            val install = PlatformHooks.installUpdate
            if (PlatformHooks.updateReady && install != null && !updateLater) {
                Box(Modifier.fillMaxSize().safeDrawingPadding(), contentAlignment = Alignment.BottomCenter) {
                    UpdateBar(onRestart = install, onLater = { updateLater = true })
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

/** Shown once a new version has downloaded in the background. */
@Composable
private fun UpdateBar(onRestart: () -> Unit, onLater: () -> Unit) {
    val street = LocalStreet.current
    Row(
        Modifier
            .padding(Space.l)
            .widthIn(max = 480.dp)
            .fillMaxWidth()
            .background(street.surfaceRaised, MaterialTheme.shapes.medium)
            .border(1.dp, street.outline, MaterialTheme.shapes.medium)
            .padding(start = Space.l, end = Space.xs)
            .semantics { liveRegion = LiveRegionMode.Polite },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            "A new version is ready.",
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f).padding(vertical = Space.m),
        )
        TextButton(onClick = onLater, modifier = Modifier.heightIn(min = Space.touch)) {
            Text("Later", color = street.textDim)
        }
        TextButton(onClick = onRestart, modifier = Modifier.heightIn(min = Space.touch)) { Text("Restart") }
    }
}

@Composable
private fun BackQuestion(ask: Navigator.Ask, losesTaps: Boolean, onAnswer: (Boolean) -> Unit) {
    val leave = ask == Navigator.Ask.LeaveStreet
    AlertDialog(
        onDismissRequest = { onAnswer(false) },
        title = { Text(if (leave) "End this game?" else "Exit Borrowed Light?") },
        text = {
            Text(
                when {
                    !leave -> "Are you sure you want to exit? Your progress is saved."
                    losesTaps -> "Are you sure? Your taps on this street will be lost."
                    else -> "Are you sure? Your taps are saved, so you can finish this street later."
                },
            )
        },
        confirmButton = { TextButton(onClick = { onAnswer(true) }) { Text(if (leave) "End game" else "Exit") } },
        dismissButton = { TextButton(onClick = { onAnswer(false) }) { Text(if (leave) "Keep playing" else "Stay") } },
    )
}
