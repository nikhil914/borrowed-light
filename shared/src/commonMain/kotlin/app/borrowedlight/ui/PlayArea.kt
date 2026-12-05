package app.borrowedlight.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.borrowedlight.audio.SoundDesign
import app.borrowedlight.audio.SoundOut
import app.borrowedlight.engine.TileKind
import app.borrowedlight.game.GameSession
import app.borrowedlight.game.Hints
import app.borrowedlight.game.Progress

/**
 * The shared play screen: board, status line, hint ladder and controls.
 * [solvedPanel] is shown once the street is dark.
 */
@Composable
fun PlayArea(
    session: GameSession,
    progress: Progress,
    title: String,
    subtitle: String?,
    onBack: () -> Unit,
    backLabel: String,
    onSolved: () -> Unit,
    solvedPanel: @Composable () -> Unit,
) {
    val street = LocalStreet.current
    val board = session.board
    val focus = remember { FocusRequester() }
    var hover by remember(session) { mutableIntStateOf(-1) }
    var cursor by remember(session) { mutableIntStateOf(-1) }
    var announcement by remember(session) { mutableStateOf(statusLine(session)) }
    var confirmSpoiler by remember { mutableStateOf(false) }
    var showSplit by remember { mutableStateOf(progress.alwaysShowSplit) }
    val hintsAllowed = !session.litOnly

    LaunchedEffect(session) { focus.tryRequest() }

    fun doTap(i: Int) {
        val e = session.tap(i) ?: run {
            if (session.litOnly && !session.solved) announcement = "Lend only what you have: tap a lit lantern."
            return
        }
        if (progress.sound) SoundOut.play(SoundDesign.forTap(board, e))
        val changed = e.toggled.countOneBits()
        announcement = "Toggled $changed lantern${if (changed == 1) "" else "s"}. ${statusLine(session)}"
        if (session.solved) {
            if (progress.sound) SoundOut.play(SoundDesign.forWin())
            announcement = "Every light is out. The street sleeps."
            onSolved()
        }
    }

    fun undo() {
        val e = session.undo() ?: return
        if (progress.sound) SoundOut.play(SoundDesign.forTap(board, e))
        announcement = "Undid a tap. ${statusLine(session)}"
    }

    fun reset() {
        session.reset()
        announcement = "Street reset. ${statusLine(session)}"
    }

    fun nextHint() {
        if (!hintsAllowed || session.solved) return
        if (session.hintTier + 1 == Hints.MAX_TIER) confirmSpoiler = true
        else if (session.hintTier < Hints.MAX_TIER) session.hintTier++
    }

    fun moveCursor(dr: Int, dc: Int) {
        if (cursor < 0) { cursor = 0; return }
        val t = board.tiles[cursor]
        var r = t.row + dr
        var c = t.col + dc
        while (r in 0 until board.rows && c in 0 until board.cols) {
            val j = board.indexAt(r, c)
            if (j >= 0) { cursor = j; return }
            r += dr; c += dc
        }
    }

    val hint = if (hintsAllowed && !session.solved) Hints.view(board, session.lit, session.hintTier) else null

    Column(
        Modifier.fillMaxSize()
            .focusRequester(focus)
            .focusable()
            .onPreviewKeyEvent { ev ->
                if (ev.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                when (ev.key) {
                    Key.DirectionUp -> moveCursor(-1, 0)
                    Key.DirectionDown -> moveCursor(1, 0)
                    Key.DirectionLeft -> moveCursor(0, -1)
                    Key.DirectionRight -> moveCursor(0, 1)
                    Key.Spacebar, Key.Enter, Key.NumPadEnter -> if (cursor >= 0) doTap(cursor) else cursor = 0
                    Key.U, Key.Z, Key.Backspace -> undo()
                    Key.R -> reset()
                    Key.H -> nextHint()
                    Key.Escape -> onBack()
                    else -> return@onPreviewKeyEvent false
                }
                true
            },
    ) {
        TopBar(title, onBack, backLabel)
        if (subtitle != null) {
            Text(
                subtitle, color = street.textDim, textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
            )
        }
        if (session.litOnly) {
            Text(
                "Lend only what you have: only lit lanterns can be tapped.", color = street.mark,
                style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
            )
        }
        BoardView(
            board = board,
            look = BoardLook(
                lit = session.lit,
                marks = session.marks,
                hint = hint,
                showSplit = showSplit,
                focus = if (cursor >= 0) cursor else hover,
                keyboardCursor = cursor,
                reducedMotion = progress.reducedMotion,
                solved = session.solved,
            ),
            lastEvent = session.lastEvent,
            onTap = { cursor = -1; doTap(it) },
            onHover = { i, on -> if (on) hover = i else if (hover == i) hover = -1 },
            modifier = Modifier.weight(1f).fillMaxWidth().padding(16.dp),
            describe = { i -> describeTile(session, i) },
        )
        Text(
            announcement,
            color = street.textDim,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
                .semantics { liveRegion = LiveRegionMode.Polite },
        )
        if (hint != null) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
            ) {
                Column(Modifier.padding(12.dp)) {
                    Text("Hint ${hint.tier}/${Hints.MAX_TIER}: ${Hints.tierNames[hint.tier]}", color = street.hint, fontWeight = FontWeight.SemiBold)
                    Text(hint.message)
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        AnimatedVisibility(
            visible = session.solved,
            enter = fadeIn(if (progress.reducedMotion) tween(0) else tween(900, delayMillis = 300)),
        ) {
            Card(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
                Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("The street sleeps.", style = MaterialTheme.typography.titleLarge, color = street.lampLit)
                    Spacer(Modifier.height(6.dp))
                    solveSummary(session).forEach { Text(it, textAlign = TextAlign.Center) }
                    Spacer(Modifier.height(10.dp))
                    solvedPanel()
                }
            }
        }
        if (!session.solved) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedButton(onClick = { undo() }, enabled = session.taps > 0) { Text("Undo") }
                OutlinedButton(onClick = { reset() }, enabled = session.taps > 0) { Text("Reset") }
                if (hintsAllowed) {
                    OutlinedButton(onClick = { nextHint() }, enabled = session.hintTier < Hints.MAX_TIER) {
                        Text(if (session.hintTier == 0) "Hint" else "Hint ${session.hintTier + 1}")
                    }
                }
                FilterChip(selected = showSplit, onClick = { showSplit = !showSplit }, label = { Text("Shades") })
            }
        }
    }

    if (confirmSpoiler) {
        AlertDialog(
            onDismissRequest = { confirmSpoiler = false },
            title = { Text("Show the full answer?") },
            text = { Text("This spoils the street. The answer updates as you play, so you can still finish it yourself.") },
            confirmButton = { TextButton(onClick = { session.hintTier = Hints.MAX_TIER; confirmSpoiler = false }) { Text("Show answer") } },
            dismissButton = { TextButton(onClick = { confirmSpoiler = false }) { Text("Not yet") } },
        )
    }
}

private fun statusLine(s: GameSession): String {
    val lit = s.lit.countOneBits()
    return "$lit still lit · ${s.taps} tap${if (s.taps == 1) "" else "s"}"
}

private fun describeTile(s: GameSession, i: Int): String {
    val t = s.board.tiles[i]
    val kind = when (t.kind) {
        TileKind.NORMAL -> "Lantern"
        TileKind.BRIDGE -> "Bridge lantern, reaches all eight neighbours"
        TileKind.SELF -> "Self-lighting lantern, also flips itself"
    }
    return "$kind, row ${t.row + 1}, column ${t.col + 1}"
}

/** Shown after the solve: the optimum, never a par gate. */
fun solveSummary(s: GameSession): List<String> {
    val lines = mutableListOf<String>()
    val n = s.taps
    val m = s.shortest
    lines += "Solved in $n tap${if (n == 1) "" else "s"}. The shortest is $m."
    when {
        n == m -> lines += "That is the shortest possible."
        s.marks.countOneBits() == m -> lines += "${n - m} of your taps cancelled each other out."
        else -> lines += "This street has more than one answer. Another one is shorter."
    }
    val setbacks = s.setbacks.count { it }
    if (setbacks > 0) {
        lines += "You relit lanterns $setbacks time${if (setbacks == 1) "" else "s"} on the way. Sometimes that is the only way down."
    }
    if (s.hintTier > 0) lines += "Hints used: ${s.hintTier} of ${Hints.MAX_TIER}."
    return lines
}

@Composable
fun SolvedButtons(content: @Composable () -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.widthIn(max = 480.dp)) { content() }
}

private fun FocusRequester.tryRequest() {
    try {
        requestFocus()
    } catch (_: IllegalStateException) {
        // Not attached yet; keyboard focus is optional.
    }
}
