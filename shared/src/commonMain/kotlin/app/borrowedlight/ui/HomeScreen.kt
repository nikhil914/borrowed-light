package app.borrowedlight.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.borrowedlight.engine.parsePuzzle
import app.borrowedlight.game.Daily
import app.borrowedlight.game.Progress
import app.borrowedlight.levels.Levels

@Composable
fun HomeScreen(progress: Progress, navigate: (Screen) -> Unit) {
    val street = LocalStreet.current
    val feedback = rememberFeedback(progress)
    var showRules by remember { mutableStateOf(false) }
    fun go(s: Screen) { feedback.click(); navigate(s) }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(Space.xl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        StaticBoard(parsePuzzle(listOf("o#o", "#o#", "o#o")), Modifier.widthIn(max = 140.dp))
        Spacer(Modifier.height(Space.l))
        Text(
            "Borrowed Light",
            style = MaterialTheme.typography.displaySmall,
            color = street.lampLit,
            textAlign = TextAlign.Center,
            modifier = Modifier.semantics { heading() },
        )
        Text("The switch never controls itself.", color = street.textDim, textAlign = TextAlign.Center)
        Spacer(Modifier.height(Space.xxl))
        val solved = progress.solved.size
        val resume = progress.resumeLevel()
        val halfDone = progress.inProgress(resume).isNotEmpty()
        val w = Modifier.widthIn(min = 240.dp).heightIn(min = Space.touch)
        Button(onClick = { go(Screen.Play(resume)) }, modifier = w) {
            Text(
                when {
                    solved == 0 && !halfDone -> "Play"
                    progress.allSolved -> "Replay street $resume"
                    else -> "Continue · street $resume"
                },
                style = MaterialTheme.typography.titleMedium,
            )
        }
        Spacer(Modifier.height(Space.m))
        OutlinedButton(onClick = { go(Screen.LevelSelect) }, modifier = w) { Text("Streets · $solved of ${Levels.all.size}") }
        Spacer(Modifier.height(Space.m))
        val streak = remember(progress.dailyVersion) { progress.streak(Daily.today()).current }
        OutlinedButton(onClick = { go(Screen.Daily) }, modifier = w) {
            Text(if (streak >= 2) "Tonight's street · streak $streak" else "Tonight's street")
        }
        Spacer(Modifier.height(Space.m))
        OutlinedButton(onClick = { go(Screen.Workshop) }, modifier = w) { Text("Workshop") }
        Spacer(Modifier.height(Space.l))
        Row(horizontalArrangement = Arrangement.spacedBy(Space.s)) {
            TextButton(onClick = { feedback.click(); showRules = true }, modifier = Modifier.heightIn(min = Space.touch)) { Text("How to play") }
            TextButton(onClick = { go(Screen.Settings) }, modifier = Modifier.heightIn(min = Space.touch)) { Text("Settings") }
        }
    }
    if (showRules) {
        AlertDialog(
            onDismissRequest = { showRules = false },
            confirmButton = { TextButton(onClick = { showRules = false }) { Text("Got it") } },
            title = { Text("How to play") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(Space.s)) {
                    Text("Turn every light off.", style = MaterialTheme.typography.titleSmall)
                    Text("• A tap flips the lanterns next to it, never the one you tap.")
                    Text("• Tap a marked lantern again to take the tap back. Order never matters.")
                    Text(
                        "Keys: arrows move · Space taps · U undo · R reset · H hint · Esc back",
                        color = street.textDim, style = MaterialTheme.typography.bodySmall,
                    )
                }
            },
        )
    }
}
