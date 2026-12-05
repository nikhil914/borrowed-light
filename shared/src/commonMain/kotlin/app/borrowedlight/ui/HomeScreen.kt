package app.borrowedlight.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.borrowedlight.engine.parsePuzzle
import app.borrowedlight.game.Progress
import app.borrowedlight.levels.Levels

@Composable
fun HomeScreen(progress: Progress, navigate: (Screen) -> Unit) {
    val street = LocalStreet.current
    var showRules by remember { mutableStateOf(false) }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        StaticBoard(parsePuzzle(listOf("o#o", "#o#", "o#o")), Modifier.widthIn(max = 140.dp))
        Spacer(Modifier.height(16.dp))
        Text(
            "Borrowed Light",
            style = MaterialTheme.typography.displaySmall,
            fontWeight = FontWeight.Bold,
            color = street.lampLit,
            modifier = Modifier.semantics { heading() },
        )
        Text("The switch never controls itself.", color = street.textDim, textAlign = TextAlign.Center)
        Spacer(Modifier.height(28.dp))
        val solved = progress.solved.size
        val w = Modifier.widthIn(min = 240.dp)
        Button(onClick = { navigate(Screen.Play(progress.nextLevel())) }, modifier = w) {
            Text(if (solved == 0) "Start" else if (progress.allSolved) "Replay" else "Continue: street ${progress.nextLevel()}")
        }
        Spacer(Modifier.height(10.dp))
        OutlinedButton(onClick = { navigate(Screen.LevelSelect) }, modifier = w) { Text("Streets ($solved/${Levels.all.size})") }
        Spacer(Modifier.height(10.dp))
        OutlinedButton(onClick = { navigate(Screen.Daily) }, modifier = w) { Text("Tonight's street") }
        Spacer(Modifier.height(10.dp))
        OutlinedButton(onClick = { navigate(Screen.Workshop) }, modifier = w) { Text("Workshop") }
        Spacer(Modifier.height(10.dp))
        TextButton(onClick = { showRules = true }) { Text("How to play") }
        TextButton(onClick = { navigate(Screen.Settings) }) { Text("Settings") }
    }
    if (showRules) {
        AlertDialog(
            onDismissRequest = { showRules = false },
            confirmButton = { TextButton(onClick = { showRules = false }) { Text("Got it") } },
            title = { Text("How to play") },
            text = {
                Text(
                    "Tapping a lantern flips its neighbours above, below, left and right between lit and dark. " +
                        "The tapped lantern itself never changes.\n\n" +
                        "Put the whole street to sleep: turn every light off.\n\n" +
                        "A small mark shows each lantern you have tapped. Tap it again to take the tap back. " +
                        "The order of taps never matters.\n\n" +
                        "Hover or move the keyboard cursor over a lantern to preview what it reaches. " +
                        "Keys: arrows move, Space or Enter taps, U undoes, R resets, H opens a hint."
                )
            },
        )
    }
}
