package app.borrowedlight.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import app.borrowedlight.engine.Analysis
import app.borrowedlight.engine.Puzzle
import app.borrowedlight.game.Daily
import app.borrowedlight.game.GameSession
import app.borrowedlight.game.Progress
import app.borrowedlight.levels.Levels
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun LevelScreen(level: Int, progress: Progress, onBack: () -> Unit, onNext: (Int) -> Unit) {
    val l = Levels.all[level - 1]
    val litOnly = progress.litOnly && progress.allSolved
    var attempt by remember(level) { mutableStateOf(0) }
    val session = remember(level, litOnly, attempt) { GameSession(l.puzzle, litOnly) }
    PlayArea(
        session = session,
        progress = progress,
        title = "${l.number} · ${l.title}",
        subtitle = l.caption,
        onBack = onBack,
        backLabel = "Streets",
        onSolved = { if (!litOnly) progress.recordSolve(l.number, session.taps) },
    ) {
        SolvedButtons {
            OutlinedButton(onClick = { attempt++ }) { Text("Again") }
            if (level < Levels.all.size) {
                Button(onClick = { onNext(level + 1) }) { Text("Next street") }
            } else {
                Button(onClick = onBack) { Text("All streets") }
            }
        }
        if (level == Levels.all.size && progress.allSolved && !progress.litOnly) {
            Text(
                "Every street sleeps. A new rule waits in Settings: Lend only what you have.",
                color = LocalStreet.current.mark,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
    }
}

@Composable
fun DailyScreen(progress: Progress, onBack: () -> Unit) {
    val date = remember { Daily.today() }
    var made by remember { mutableStateOf<Triple<Puzzle, Analysis, Daily.Spec>?>(null) }
    LaunchedEffect(date) { made = withContext(Dispatchers.Default) { Daily.puzzleFor(date) } }
    val m = made
    if (m == null) {
        Column(Modifier.fillMaxSize()) {
            TopBar("Tonight's street", onBack)
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator()
                    Text("Lighting tonight's street…", modifier = Modifier.padding(12.dp))
                }
            }
        }
        return
    }
    val (puzzle, _, spec) = m
    var attempt by remember { mutableStateOf(0) }
    val session = remember(puzzle, attempt) { GameSession(puzzle) }
    @Suppress("DEPRECATION")
    val clipboard = LocalClipboardManager.current
    var copied by remember { mutableStateOf(false) }
    val previous = progress.dailyResult(date.toString())
    PlayArea(
        session = session,
        progress = progress,
        title = "Tonight · $date",
        subtitle = "${spec.label}: ${spec.rows}×${spec.cols}." + (previous?.let { " Your best tonight: $it taps." } ?: ""),
        onBack = onBack,
        backLabel = "Home",
        onSolved = { progress.recordDaily(date.toString(), session.taps) },
    ) {
        SolvedButtons {
            OutlinedButton(onClick = { attempt++; copied = false }) { Text("Again") }
            Button(onClick = {
                clipboard.setText(AnnotatedString(Daily.shareText(date, spec, session.taps, session.shortest, session.setbacks.toList(), session.hintTier)))
                copied = true
            }) { Text(if (copied) "Copied" else "Copy result") }
        }
        Text("Same street for everyone tonight. The share card shows your setbacks, not your taps.",
            color = LocalStreet.current.textDim, modifier = Modifier.padding(top = 8.dp))
    }
}

@Composable
fun CustomScreen(puzzle: Puzzle, progress: Progress, onBack: () -> Unit) {
    var attempt by remember { mutableStateOf(0) }
    val session = remember(puzzle, attempt) { GameSession(puzzle) }
    PlayArea(
        session = session,
        progress = progress,
        title = "Your street",
        subtitle = "Code: ${puzzle.code()}",
        onBack = onBack,
        backLabel = "Workshop",
        onSolved = {},
    ) {
        SolvedButtons {
            OutlinedButton(onClick = { attempt++ }) { Text("Again") }
            Button(onClick = onBack) { Text("Back to workshop") }
        }
    }
}

@Composable
fun SettingsScreen(progress: Progress, onBack: () -> Unit) {
    Column(Modifier.fillMaxSize()) {
        TopBar("Settings", onBack)
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp)) {
            SettingRow("Sound", "Neighbours sing as the light reaches them.", progress.sound) { progress.sound = it }
            SettingRow("Reduced motion", "No travelling light, no fades.", progress.reducedMotion) { progress.reducedMotion = it }
            SettingRow("High contrast", "Stronger colours and outlines.", progress.highContrast) { progress.highContrast = it }
            SettingRow("Always show shades", "Start every street with the two cobble shades marked.", progress.alwaysShowSplit) { progress.alwaysShowSplit = it }
            SettingRow(
                "Lend only what you have",
                if (progress.allSolved) "Only lit lanterns can be tapped, so order matters. Hints are off."
                else "Put all ${Levels.all.size} streets to sleep to unlock this rule.",
                progress.litOnly,
                enabled = progress.allSolved,
            ) { progress.litOnly = it }
        }
    }
}

@Composable
private fun SettingRow(title: String, detail: String, value: Boolean, enabled: Boolean = true, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 10.dp).semantics(mergeDescendants = true) { role = Role.Switch },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(detail, color = LocalStreet.current.textDim, style = MaterialTheme.typography.bodySmall)
        }
        Switch(checked = value, onCheckedChange = onChange, enabled = enabled)
    }
}
