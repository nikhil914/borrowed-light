package app.borrowedlight.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import app.borrowedlight.game.Daily
import app.borrowedlight.game.Progress
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus

/** How many past nights the archive lists. */
private const val ARCHIVE_NIGHTS = 30

/** Past nights' streets, newest first, with the streak at the top. */
@Composable
fun DailyArchiveScreen(progress: Progress, onBack: () -> Unit, backLabel: String, onPlay: (LocalDate) -> Unit) {
    val street = LocalStreet.current
    val feedback = rememberFeedback(progress)
    val today = remember { Daily.today() }
    val streak = remember(progress.dailyVersion) { progress.streak(today) }
    Column(Modifier.fillMaxSize()) {
        TopBar("Past nights", onBack, backLabel)
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = Space.l, vertical = Space.s)) {
            Text(streakLine(streak.current, streak.skipReady), color = street.mark)
            if (streak.best > streak.current) {
                Text("Longest streak: ${streak.best} nights.", color = street.textDim, style = MaterialTheme.typography.bodySmall)
            }
            Text(
                "Missed a night? Play it here. Archive solves don't change your streak.",
                color = street.textDim, style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(top = Space.xs, bottom = Space.s),
            )
            for (back in 1..ARCHIVE_NIGHTS) {
                val date = today.minus(back, DateTimeUnit.DAY)
                val spec = Daily.specFor(date)
                val best = progress.dailyResult(date.toString())
                val skipped = streak.skipUsedOn == date.toEpochDays().toInt()
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 56.dp)
                        .clickable(role = Role.Button, onClickLabel = "Play") { feedback.click(); onPlay(date) }
                        .padding(vertical = Space.s),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("$date · ${spec.label}", style = MaterialTheme.typography.titleMedium)
                        Text("${spec.rows}×${spec.cols}", color = street.textDim, style = MaterialTheme.typography.bodySmall)
                    }
                    Text(
                        when {
                            best != null -> "Solved · $best taps"
                            skipped -> "Skipped"
                            else -> "Not played"
                        },
                        color = if (best != null) street.lampLit else street.textDim,
                    )
                }
                HorizontalDivider()
            }
        }
    }
}
