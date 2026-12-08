package app.borrowedlight.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.FilterChip
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.ImeAction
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
fun LevelScreen(
    level: Int,
    progress: Progress,
    onBack: () -> Unit,
    backLabel: String,
    onNext: (Int) -> Unit,
    onAllStreets: () -> Unit,
) {
    val l = Levels.all[level - 1]
    val litOnly = progress.litOnly && progress.allSolved
    var attempt by remember(level) { mutableStateOf(0) }
    val feedback = rememberFeedback(progress)
    val session = remember(level, litOnly, attempt) {
        GameSession(l.puzzle, litOnly).also { if (!litOnly) it.restore(progress.inProgress(level)) }
    }
    PlayArea(
        session = session,
        progress = progress,
        title = "${l.number} · ${l.title}",
        subtitle = l.caption,
        onBack = onBack,
        backLabel = backLabel,
        onSolved = { if (!litOnly) progress.recordSolve(l.number, session.taps) },
        onChanged = { if (!litOnly && !session.solved) progress.saveInProgress(level, session.tapOrder) },
        guideFirstTaps = level == 1 && !litOnly,
    ) {
        SolvedButtons {
            OutlinedButton(onClick = { feedback.click(); attempt++ }, modifier = Modifier.heightIn(min = Space.touch)) { Text("Again") }
            if (level < Levels.all.size) {
                Button(onClick = { feedback.click(); onNext(level + 1) }, modifier = Modifier.heightIn(min = Space.touch)) { Text("Next street") }
            } else {
                Button(onClick = { feedback.click(); onAllStreets() }, modifier = Modifier.heightIn(min = Space.touch)) { Text("All streets") }
            }
        }
        if (level == Levels.all.size && progress.allSolved && !progress.litOnly) {
            Text(
                "Every street sleeps. A new rule waits in Settings: Lend only what you have.",
                color = LocalStreet.current.mark,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = Space.s),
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
            TopBar("Tonight's street", onBack, "Home")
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(progress: Progress, onBack: () -> Unit) {
    val feedback = rememberFeedback(progress)
    var redeeming by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize()) {
        TopBar("Settings", onBack, "Home")
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = Space.l, vertical = Space.s)) {
            SectionTitle("Look")
            ChoiceRow(
                "Theme", listOf("system" to "Device", "dark" to "Night", "light" to "Day"), progress.themeMode,
            ) { feedback.click(); progress.themeMode = it }
            ChoiceRow(
                "Text size", listOf("100" to "Default", "115" to "Large", "130" to "Larger"), progress.textScalePercent.toString(),
            ) { feedback.click(); progress.textScalePercent = it.toInt() }
            SettingRow("High contrast", "Stronger colours and outlines.", progress.highContrast) { progress.highContrast = it; feedback.toggle(it) }
            SettingRow("Always show shades", "Start every street with the two cobble shades marked.", progress.alwaysShowSplit) { progress.alwaysShowSplit = it; feedback.toggle(it) }
            SectionTitle("Feel")
            SettingRow("Sound", "Neighbours sing as the light reaches them.", progress.sound) { progress.sound = it; feedback.toggle(it) }
            SettingRow("Vibration", "A light tap under your finger, where the device supports it.", progress.haptics) { progress.haptics = it; feedback.toggle(it) }
            SettingRow("Reduced motion", "No travelling light, fades or slides. Your device's own setting is also followed.", progress.reducedMotion) { progress.reducedMotion = it; feedback.toggle(it) }
            SectionTitle("Rules")
            SettingRow(
                "Lend only what you have",
                if (progress.allSolved) "Only lit lanterns can be tapped, so order matters. Hints are off."
                else "Put all ${Levels.all.size} streets to sleep to unlock this rule.",
                progress.litOnly,
                enabled = progress.allSolved,
            ) { progress.litOnly = it; feedback.toggle(it) }
            SectionTitle("Hints")
            Row(
                Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(vertical = Space.s),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(Modifier.weight(1f).padding(end = Space.m)) {
                    Text("You have ${progress.hints} hint${if (progress.hints == 1) "" else "s"}", style = MaterialTheme.typography.titleMedium)
                    Text("Every new street you solve earns one.", color = LocalStreet.current.textDim, style = MaterialTheme.typography.bodySmall)
                }
                TextButton(onClick = { feedback.click(); redeeming = true }, modifier = Modifier.heightIn(min = Space.touch)) { Text("Enter code") }
            }
        }
    }
    if (redeeming) RedeemDialog(progress, onClose = { redeeming = false })
}

@Composable
private fun RedeemDialog(progress: Progress, onClose: () -> Unit) {
    var code by remember { mutableStateOf("") }
    var result by remember { mutableStateOf<String?>(null) }
    fun submit() {
        result = when (val r = progress.redeem(code)) {
            is Progress.Redeem.Added -> "Added ${r.hints} hints."
            Progress.Redeem.AlreadyUsed -> "This code was already used here."
            Progress.Redeem.Invalid -> "That code doesn't work."
        }
    }
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text("Enter code") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(Space.s)) {
                OutlinedTextField(
                    value = code,
                    onValueChange = { code = it.take(20); result = null },
                    singleLine = true,
                    label = { Text("Code") },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters, imeAction = ImeAction.Done),
                    modifier = Modifier.fillMaxWidth(),
                )
                result?.let { Text(it, color = LocalStreet.current.mark) }
            }
        },
        confirmButton = { TextButton(onClick = { submit() }, enabled = code.isNotBlank()) { Text("Redeem") } },
        dismissButton = { TextButton(onClick = onClose) { Text("Close") } },
    )
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text, style = MaterialTheme.typography.titleSmall, color = LocalStreet.current.lampLit,
        modifier = Modifier.padding(top = Space.l, bottom = Space.xs).semantics { heading() },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChoiceRow(title: String, options: List<Pair<String, String>>, selected: String, onSelect: (String) -> Unit) {
    Column(Modifier.fillMaxWidth().padding(vertical = Space.s)) {
        Text(title, style = MaterialTheme.typography.titleMedium)
        FlowRow(
            Modifier.selectableGroup().padding(top = Space.xs),
            horizontalArrangement = Arrangement.spacedBy(Space.s),
        ) {
            options.forEach { (value, label) ->
                FilterChip(
                    selected = selected == value,
                    onClick = { onSelect(value) },
                    label = { Text(label) },
                    modifier = Modifier.heightIn(min = Space.touch).semantics { role = Role.RadioButton },
                )
            }
        }
    }
}

/** The whole row toggles, not only the small switch, so the tap target is the full width. */
@Composable
private fun SettingRow(title: String, detail: String, value: Boolean, enabled: Boolean = true, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 64.dp)
            .toggleable(value = value, enabled = enabled, role = Role.Switch, onValueChange = onChange)
            .padding(vertical = Space.s),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(Modifier.weight(1f).padding(end = Space.m)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(detail, color = LocalStreet.current.textDim, style = MaterialTheme.typography.bodySmall)
        }
        Switch(checked = value, onCheckedChange = null, enabled = enabled)
    }
}
