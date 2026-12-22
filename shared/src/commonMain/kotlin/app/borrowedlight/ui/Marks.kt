package app.borrowedlight.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.borrowedlight.game.Progress
import app.borrowedlight.levels.Chapter
import app.borrowedlight.levels.Keepsakes
import app.borrowedlight.levels.Levels

enum class Mark { SHORTEST, DIMMEST }

/** A diamond for the shortest answer, a crescent for the dimmest route. Filled once earned. */
@Composable
fun MarkIcon(mark: Mark, earned: Boolean, color: Color, size: Dp = 12.dp) {
    Canvas(Modifier.size(size)) {
        val s = this.size.minDimension
        val c = Offset(s / 2, s / 2)
        val r = s * 0.42f
        val path = when (mark) {
            Mark.SHORTEST -> Path().apply {
                moveTo(c.x, c.y - r); lineTo(c.x + r, c.y); lineTo(c.x, c.y + r); lineTo(c.x - r, c.y); close()
            }
            Mark.DIMMEST -> Path.combine(
                PathOperation.Difference,
                Path().apply { addOval(Rect(c, r)) },
                Path().apply { addOval(Rect(c + Offset(r * 0.65f, -r * 0.35f), r * 0.85f)) },
            )
        }
        drawPath(path, color, style = if (earned) Fill else Stroke(width = s * 0.09f))
    }
}

/** What the marks on the street list mean. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MarkLegend(modifier: Modifier = Modifier) {
    val street = LocalStreet.current
    FlowRow(modifier, horizontalArrangement = Arrangement.spacedBy(Space.l), verticalArrangement = Arrangement.spacedBy(Space.xs)) {
        for ((mark, name) in listOf(Mark.SHORTEST to "Shortest answer", Mark.DIMMEST to "Dimmest route")) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.xs)) {
                MarkIcon(mark, earned = true, color = street.lampLit)
                Text(name, color = street.textDim, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

/** "6 of 10 asleep · 4 shortest · 2 dimmest" */
fun chapterTally(progress: Progress, chapter: Chapter): String {
    val streets = Levels.inChapter(chapter)
    val shortest = streets.count { progress.hasShortest(it.number) }
    return buildString {
        append("${streets.count { it.number in progress.solved }} of ${streets.size} asleep · $shortest shortest")
        if (streets.any { it.hasDimmest }) append(" · ${streets.count { progress.hasDimmest(it.number) }} dimmest")
    }
}

/** Shown on the win card when a chapter's last street goes dark: its lanterns go out one by one. */
@Composable
fun ChapterEnding(chapter: Chapter, progress: Progress, onKeep: () -> Unit) {
    val street = LocalStreet.current
    val reduced = LocalReducedMotion.current
    val keepsake = remember(chapter) { Keepsakes.of(chapter) }
    val keepsakeColor = Color(if (street.isDark) keepsake.night else keepsake.day)
    val streets = remember(chapter) { Levels.inChapter(chapter).size }
    val dusk = remember(chapter) { Animatable(if (reduced) 1f else 0f) }
    LaunchedEffect(chapter) {
        if (!reduced) dusk.animateTo(1f, tween(Motion.CELEBRATE * 2, delayMillis = Motion.CELEBRATE, easing = LinearEasing))
    }
    Column(Modifier.fillMaxWidth().padding(bottom = Space.m), horizontalAlignment = Alignment.CenterHorizontally) {
        HorizontalDivider(color = street.outline.copy(alpha = 0.5f))
        Spacer(Modifier.height(Space.m))
        Text(
            "${chapter.name}: every street asleep", style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center, modifier = Modifier.semantics { heading() },
        )
        Canvas(Modifier.padding(vertical = Space.s).size(width = 22.dp * streets, height = 22.dp)) {
            val cell = size.width / streets
            for (i in 0 until streets) {
                val out = (dusk.value * streets - i).coerceIn(0f, 1f)
                val c = Offset((i + 0.5f) * cell, size.height / 2)
                drawCircle(street.lampOff.copy(alpha = out), radius = cell * 0.26f, center = c, style = Stroke(width = cell * 0.08f))
                drawCircle(keepsakeColor.copy(alpha = 1f - out), radius = cell * 0.3f, center = c)
            }
        }
        Text(chapterTally(progress, chapter), color = street.textDim, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center)
        Spacer(Modifier.height(Space.s))
        val inUse = progress.lanternId == keepsake.id
        OutlinedButton(onClick = onKeep, enabled = !inUse, modifier = Modifier.heightIn(min = Space.touch)) {
            Canvas(Modifier.padding(end = Space.s).size(14.dp)) { drawCircle(keepsakeColor) }
            Text(if (inUse) "${keepsake.name} lanterns lit" else "Light ${keepsake.name} lanterns")
        }
    }
}
