package app.borrowedlight.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.borrowedlight.game.Progress
import app.borrowedlight.levels.Levels

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LevelSelectScreen(progress: Progress, onBack: () -> Unit, onPlay: (Int) -> Unit) {
    val street = LocalStreet.current
    Column(Modifier.fillMaxSize()) {
        TopBar("Streets", onBack)
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp)) {
            Levels.all.groupBy { it.chapter }.forEach { (chapter, levels) ->
                Text(chapter.name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold,
                    color = street.lampLit, modifier = Modifier.semantics { heading() })
                Text(chapter.blurb, color = street.textDim)
                FlowRow(
                    Modifier.fillMaxWidth().padding(vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    levels.forEach { l ->
                        val unlocked = progress.isUnlocked(l.number)
                        val done = l.number in progress.solved
                        val label = when {
                            done -> "Street ${l.number}, ${l.title}, solved in ${progress.best(l.number)} taps"
                            unlocked -> "Street ${l.number}, ${l.title}"
                            else -> "Street ${l.number}, locked. Solve more streets to open it."
                        }
                        val m = Modifier.size(width = 104.dp, height = 72.dp).semantics { contentDescription = label }
                        val content: @Composable () -> Unit = {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("${l.number}", fontWeight = FontWeight.Bold)
                                Text(
                                    if (!unlocked) "locked" else if (done) "${progress.best(l.number)} taps" else l.title,
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                )
                            }
                        }
                        if (done) {
                            Button(onClick = { onPlay(l.number) }, modifier = m, contentPadding = ButtonDefaults.TextButtonContentPadding) { content() }
                        } else {
                            OutlinedButton(onClick = { onPlay(l.number) }, enabled = unlocked, modifier = m,
                                contentPadding = ButtonDefaults.TextButtonContentPadding) { content() }
                        }
                    }
                }
            }
        }
    }
}
