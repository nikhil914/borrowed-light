package app.borrowedlight.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.borrowedlight.game.Progress
import app.borrowedlight.levels.Levels
import kotlinx.coroutines.delay

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LevelSelectScreen(progress: Progress, onBack: () -> Unit, onPlay: (Int) -> Unit) {
    val street = LocalStreet.current
    val feedback = rememberFeedback(progress)
    val reduced = LocalReducedMotion.current
    var lockedNote by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(lockedNote) {
        if (lockedNote != null) { delay(3500); lockedNote = null }
    }
    val next = progress.resumeLevel()

    Column(Modifier.fillMaxSize()) {
        TopBar("Streets", onBack, "Home")
        AnimatedVisibility(
            visible = lockedNote != null,
            enter = if (reduced) fadeIn(tween(0)) else expandVertically(tween(Motion.MEDIUM, easing = Motion.enter)) + fadeIn(tween(Motion.MEDIUM)),
            exit = if (reduced) fadeOut(tween(0)) else shrinkVertically(tween(Motion.SHORT, easing = Motion.exit)) + fadeOut(tween(Motion.SHORT)),
        ) {
            Surface(
                color = street.surfaceRaised,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth().padding(horizontal = Space.l, vertical = Space.xs),
            ) {
                Text(
                    lockedNote.orEmpty(),
                    modifier = Modifier.padding(Space.m).semantics { liveRegion = LiveRegionMode.Polite },
                )
            }
        }
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = Space.l, vertical = Space.s)) {
            if (progress.solved.isNotEmpty()) MarkLegend(Modifier.padding(top = Space.xs))
            Levels.all.groupBy { it.chapter }.forEach { (chapter, levels) ->
                Text(
                    chapter.name, style = MaterialTheme.typography.titleLarge,
                    color = street.lampLit, modifier = Modifier.padding(top = Space.m).semantics { heading() },
                )
                Text(chapter.blurb, color = street.textDim)
                if (levels.any { it.number in progress.solved }) {
                    Text(chapterTally(progress, chapter), color = street.textDim, style = MaterialTheme.typography.bodySmall)
                }
                FlowRow(
                    Modifier.fillMaxWidth().padding(vertical = Space.m),
                    horizontalArrangement = Arrangement.spacedBy(Space.s),
                    verticalArrangement = Arrangement.spacedBy(Space.s),
                ) {
                    levels.forEach { l ->
                        val unlocked = progress.isUnlocked(l.number)
                        val done = l.number in progress.solved
                        val isNext = unlocked && !done && l.number == next
                        val best = progress.best(l.number)
                        val shortest = done && progress.hasShortest(l.number)
                        val dimmest = done && progress.hasDimmest(l.number)
                        val label = when {
                            done -> "Street ${l.number}, ${l.title}. Solved in $best taps." +
                                (if (shortest) " Shortest answer." else "") + (if (dimmest) " Dimmest route." else "")
                            isNext -> "Street ${l.number}, ${l.title}. Up next."
                            unlocked -> "Street ${l.number}, ${l.title}."
                            else -> "Street ${l.number}, locked."
                        }
                        val container = when {
                            done -> street.lampLit
                            else -> street.surface
                        }
                        val content = when {
                            done -> street.onLit
                            unlocked -> street.text
                            else -> street.textDim
                        }
                        val border = when {
                            isNext -> BorderStroke(2.dp, street.lampLit)
                            done -> null
                            unlocked -> BorderStroke(1.dp, street.outline)
                            else -> BorderStroke(1.dp, street.outline.copy(alpha = 0.45f))
                        }
                        Surface(
                            onClick = {
                                if (unlocked) {
                                    feedback.click(); onPlay(l.number)
                                } else {
                                    feedback.reject()
                                    val more = l.number - Levels.UNLOCK_WINDOW - progress.solved.size
                                    lockedNote = "Street ${l.number} opens after $more more solved street${if (more == 1) "" else "s"}."
                                }
                            },
                            color = container,
                            contentColor = content,
                            border = border,
                            shape = MaterialTheme.shapes.large,
                            modifier = Modifier.widthIn(min = 96.dp, max = 132.dp).heightIn(min = 72.dp)
                                .semantics(mergeDescendants = true) { contentDescription = label; role = Role.Button },
                        ) {
                            Column(
                                Modifier.padding(horizontal = Space.s, vertical = Space.s),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                            ) {
                                Text("${l.number}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                Text(
                                    when {
                                        !unlocked -> "Locked"
                                        done -> "$best taps"
                                        else -> l.title
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    textAlign = TextAlign.Center,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (done) {
                                    Row(Modifier.padding(top = Space.xs), horizontalArrangement = Arrangement.spacedBy(Space.xs)) {
                                        MarkIcon(Mark.SHORTEST, shortest, street.onLit)
                                        if (l.hasDimmest) MarkIcon(Mark.DIMMEST, dimmest, street.onLit)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
