package app.borrowedlight.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.background
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.borrowedlight.engine.parsePuzzle
import app.borrowedlight.game.GameSession
import app.borrowedlight.game.Progress

/**
 * One step of the lesson: a tiny street, what to do, and what the player should notice.
 * [only] limits taps to one lantern, so the step can't go wrong.
 */
private class Lesson(
    val rows: List<String>,
    val ask: String,
    val only: Int? = null,
    val done: (GameSession) -> Boolean = { it.solved },
    val praise: String,
    val retry: String = "",
)

private val lessons = listOf(
    Lesson(
        rows = listOf("#o"),
        ask = "Your job: turn every light off.\n\nThis lantern is on. Tap the dark lantern next to it.",
        only = 1,
        praise = "You did it! When you tap a lantern, the lanterns next to it switch.",
    ),
    Lesson(
        rows = listOf("o#o"),
        ask = "Now tap the light in the middle. Does it go off?",
        only = 1,
        done = { it.taps > 0 },
        praise = "No! It stayed on, and its neighbours lit up. The lantern you tap never changes. Only its neighbours do.",
    ),
    Lesson(
        rows = listOf("#o#"),
        ask = "Two lights. Can you turn both off with one tap?",
        praise = "Yes! The middle lantern touches both lights, so one tap switched them both.",
        retry = "Not quite. Tap the same lantern again to take that tap back, then try another one.",
    ),
)

private const val STEPS = 4

/** A short hands-on lesson. Each step shows one idea on a street of two or three lanterns. */
@Composable
fun LearnScreen(progress: Progress, onBack: () -> Unit, onDone: () -> Unit) {
    val street = LocalStreet.current
    val feedback = rememberFeedback(progress)
    var step by remember { mutableIntStateOf(0) }
    Column(Modifier.fillMaxSize()) {
        TopBar("How to play", onBack, "Home")
        Column(
            Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = Space.xl),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            StepDots(step)
            Spacer(Modifier.height(Space.l))
            if (step < lessons.size) {
                LessonStep(lessons[step], step, progress, onNext = { feedback.click(); step++ })
            } else {
                Summary()
                Spacer(Modifier.height(Space.xl))
                Button(
                    onClick = { feedback.click(); onDone() },
                    modifier = Modifier.widthIn(min = 240.dp).heightIn(min = Space.touch),
                ) { Text("Start playing", style = MaterialTheme.typography.titleMedium) }
                Spacer(Modifier.height(Space.s))
                OutlinedButton(
                    onClick = { feedback.click(); step = 0 },
                    modifier = Modifier.heightIn(min = Space.touch),
                ) { Text("Show me again") }
            }
            Spacer(Modifier.height(Space.l))
        }
        if (step < lessons.size) {
            OutlinedButton(
                onClick = { feedback.click(); step = lessons.size },
                modifier = Modifier.align(Alignment.CenterHorizontally).padding(bottom = Space.l).heightIn(min = Space.touch),
            ) { Text("I know how to play") }
        }
    }
}

@Composable
private fun LessonStep(lesson: Lesson, index: Int, progress: Progress, onNext: () -> Unit) {
    val street = LocalStreet.current
    val feedback = rememberFeedback(progress)
    val session = remember(index) { GameSession(parsePuzzle(lesson.rows)) }
    var rejectTile by remember(index) { mutableIntStateOf(-1) }
    var rejectSeq by remember(index) { mutableIntStateOf(0) }
    val finished = lesson.done(session)
    val board = session.board

    Text(
        lesson.ask,
        style = MaterialTheme.typography.titleLarge,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth(),
    )
    Spacer(Modifier.height(Space.xl))
    BoardView(
        board = board,
        look = BoardLook(
            lit = session.lit,
            marks = session.marks,
            reducedMotion = LocalReducedMotion.current,
            guide = if (!finished && lesson.only != null) 1L shl lesson.only else 0L,
            rejectTile = rejectTile,
            rejectSeq = rejectSeq,
        ),
        lastEvent = session.lastEvent,
        onTap = tap@{ i ->
            if (finished) return@tap
            if (lesson.only != null && i != lesson.only) {
                feedback.reject()
                rejectTile = i
                rejectSeq++
                return@tap
            }
            val e = session.tap(i) ?: return@tap
            feedback.tap(board, e)
            if (lesson.done(session)) feedback.win()
        },
        modifier = Modifier.fillMaxWidth().widthIn(max = 320.dp).aspectRatio(board.cols.toFloat() / board.rows),
        describe = { i -> if (session.isLit(i)) "Lantern, on" else "Lantern, off" },
    )
    Spacer(Modifier.height(Space.xl))
    val message = when {
        finished -> lesson.praise
        session.taps > 0 && lesson.retry.isNotEmpty() -> lesson.retry
        else -> ""
    }
    Text(
        message,
        color = if (finished) street.lampLit else street.textDim,
        style = MaterialTheme.typography.titleMedium,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().heightIn(min = 72.dp).semantics { liveRegion = LiveRegionMode.Polite },
    )
    Spacer(Modifier.height(Space.m))
    Button(
        onClick = onNext,
        enabled = finished,
        modifier = Modifier.widthIn(min = 200.dp).heightIn(min = Space.touch),
    ) { Text("Next") }
}

@Composable
private fun Summary() {
    val street = LocalStreet.current
    Text(
        "That's all there is!",
        style = MaterialTheme.typography.headlineSmall,
        color = street.lampLit,
        textAlign = TextAlign.Center,
    )
    Spacer(Modifier.height(Space.l))
    Column(verticalArrangement = Arrangement.spacedBy(Space.m), modifier = Modifier.widthIn(max = 420.dp)) {
        Rule("1", "Tap a lantern. The lanterns next to it switch on or off.")
        Rule("2", "The lantern you tap stays the same.")
        Rule("3", "Win by turning every light off.")
        Rule("4", "Tapped the wrong one? Tap it again to take it back.")
        Rule("5", "Stuck? Press Hint. A small hint first, the whole answer last.")
    }
    Spacer(Modifier.height(Space.l))
    Text(
        "Keyboard: arrows move · Space taps · U undo · R restart · H hint · Esc back",
        color = street.textDim,
        style = MaterialTheme.typography.bodySmall,
        textAlign = TextAlign.Center,
    )
}

@Composable
private fun Rule(number: String, text: String) {
    val street = LocalStreet.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier.size(36.dp).background(street.lampLit, CircleShape),
            contentAlignment = Alignment.Center,
        ) { Text(number, color = street.night, style = MaterialTheme.typography.titleMedium) }
        Text(text, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(start = Space.m))
    }
}

@Composable
private fun StepDots(step: Int) {
    val street = LocalStreet.current
    Row(
        horizontalArrangement = Arrangement.spacedBy(Space.s),
        modifier = Modifier.padding(top = Space.s).semantics { liveRegion = LiveRegionMode.Polite },
    ) {
        repeat(STEPS) { i ->
            Box(
                Modifier.size(10.dp).background(if (i <= step) street.lampLit else street.textDim.copy(alpha = 0.3f), CircleShape),
            )
        }
    }
}
