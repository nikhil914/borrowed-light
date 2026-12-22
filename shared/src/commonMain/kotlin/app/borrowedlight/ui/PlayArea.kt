package app.borrowedlight.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.borrowedlight.engine.TileKind
import app.borrowedlight.game.GameSession
import app.borrowedlight.game.Hints
import app.borrowedlight.game.Progress

/**
 * The shared play screen: board, status line, hint ladder and controls.
 * [solvedPanel] slides up over the controls once the street is dark, so the board never moves.
 * [guideFirstTaps] makes the next useful lantern pulse, to teach the first street by doing.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PlayArea(
    session: GameSession,
    progress: Progress,
    title: String,
    subtitle: String?,
    onBack: () -> Unit,
    backLabel: String,
    onSolved: () -> Unit,
    onChanged: () -> Unit = {},
    guideFirstTaps: Boolean = false,
    topTrailing: @Composable () -> Unit = {},
    solvedPanel: @Composable () -> Unit,
) {
    val street = LocalStreet.current
    val reduced = LocalReducedMotion.current
    val feedback = rememberFeedback(progress)
    val board = session.board
    val focus = remember { FocusRequester() }
    var hover by remember(session) { mutableIntStateOf(-1) }
    var cursor by remember(session) { mutableIntStateOf(-1) }
    var announcement by remember(session) { mutableStateOf(statusLine(session)) }
    var hintMenu by remember { mutableStateOf(false) }
    var showSplit by remember { mutableStateOf(progress.alwaysShowSplit) }
    var rejectTile by remember(session) { mutableIntStateOf(-1) }
    var rejectSeq by remember(session) { mutableIntStateOf(0) }
    // Two failed attempts (a reset, or wandering far past the shortest answer) offer a hint.
    var failedAttempts by remember(session) { mutableIntStateOf(0) }
    var overshootCounted by remember(session) { mutableStateOf(false) }
    var nudgeDismissed by remember(session) { mutableStateOf(false) }
    val hintsAllowed = !session.litOnly

    LaunchedEffect(session) { focus.tryRequest() }

    // A stray back gesture asks before leaving a street that is not finished.
    val nav = LocalNavigator.current
    DisposableEffect(nav, session, session.solved) {
        if (nav != null) {
            if (!session.solved) nav.guard = session else if (nav.guard === session) nav.guard = null
        }
        onDispose { if (nav?.guard === session) nav.guard = null }
    }

    fun doTap(i: Int) {
        val e = session.tap(i) ?: run {
            if (session.litOnly && !session.solved) {
                feedback.reject()
                rejectTile = i
                rejectSeq++
                announcement = "Lend only what you have: tap a lit lantern."
            }
            return
        }
        feedback.tap(board, e)
        val changed = e.toggled.countOneBits()
        announcement = "Toggled $changed lantern${if (changed == 1) "" else "s"}. ${statusLine(session)}"
        if (!overshootCounted && session.shortest > 0 && session.taps >= 2 * session.shortest + 2) {
            overshootCounted = true
            failedAttempts++
        }
        if (session.solved) {
            feedback.win()
            announcement = "Every light is out. The street sleeps."
            onSolved()
        }
        onChanged()
    }

    fun undo() {
        val e = session.undo() ?: return
        feedback.undo(board, e)
        announcement = "Undid a tap. ${statusLine(session)}"
        onChanged()
    }

    fun reset() {
        if (session.taps == 0) return
        if (!session.solved) failedAttempts++
        overshootCounted = false
        session.reset()
        feedback.reset()
        announcement = "Street restarted. ${statusLine(session)}"
        onChanged()
    }

    fun openHints() {
        if (!hintsAllowed || session.solved || session.hintTier >= Hints.MAX_TIER) return
        feedback.click()
        hintMenu = true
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

    // The solver runs only when the lights or the hint tier change, not on every hover.
    val hint = remember(session, session.lit, session.hintTier, session.solved) {
        if (hintsAllowed && !session.solved) Hints.view(board, session.lit, session.hintTier) else null
    }
    val guide = remember(session, session.lit, guideFirstTaps) {
        if (!guideFirstTaps || session.solved) 0L
        else session.remainingSolutions()?.firstOrNull()?.takeLowestOneBit() ?: 0L
    }
    val showNudge = hintsAllowed && !session.solved && session.hintTier == 0 && failedAttempts >= 2 && !nudgeDismissed

    Box(Modifier.fillMaxSize()) {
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
                        Key.H -> openHints()
                        else -> return@onPreviewKeyEvent false
                    }
                    true
                },
        ) {
            TopBar(title, onBack, backLabel, trailing = topTrailing)
            if (subtitle != null) {
                Text(
                    subtitle, color = street.textDim, textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = Space.xl),
                )
            }
            if (session.litOnly) {
                Text(
                    "Lend only what you have: only lit lanterns can be tapped.", color = street.mark,
                    style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(top = Space.xs),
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
                    reducedMotion = reduced,
                    solved = session.solved,
                    guide = guide,
                    rejectTile = rejectTile,
                    rejectSeq = rejectSeq,
                ),
                lastEvent = session.lastEvent,
                onTap = { cursor = -1; doTap(it) },
                onHover = { i, on -> if (on) hover = i else if (hover == i) hover = -1 },
                modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = Space.s, vertical = Space.l),
                describe = { i -> describeTile(session, i) },
            )
            // Short and always one line, so it never pushes the board around. Screen readers
            // hear the fuller announcement.
            Text(
                statusLine(session),
                color = street.textDim,
                textAlign = TextAlign.Center,
                maxLines = 1,
                modifier = Modifier.fillMaxWidth().padding(horizontal = Space.l)
                    .semantics { contentDescription = announcement; liveRegion = LiveRegionMode.Polite },
            )
            val panelEnter = if (reduced) fadeIn(tween(0)) else expandVertically(tween(Motion.MEDIUM, easing = Motion.enter)) + fadeIn(tween(Motion.MEDIUM))
            val panelExit = if (reduced) fadeOut(tween(0)) else shrinkVertically(tween(Motion.SHORT, easing = Motion.exit)) + fadeOut(tween(Motion.SHORT))
            // Keeps the last hint on screen while its card animates away.
            var shownHint by remember(session) { mutableStateOf(hint) }
            if (hint != null) shownHint = hint
            AnimatedVisibility(visible = hint != null, enter = panelEnter, exit = panelExit) {
                val h = shownHint ?: return@AnimatedVisibility
                Card(
                    colors = CardDefaults.cardColors(containerColor = street.surfaceRaised, contentColor = street.text),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = Space.l, vertical = Space.s),
                ) {
                    Column(Modifier.padding(Space.m)) {
                        Text(Hints.tierNames[h.tier], color = street.hint, style = MaterialTheme.typography.titleSmall)
                        Text(h.message)
                    }
                }
            }
            AnimatedVisibility(visible = showNudge, enter = panelEnter, exit = panelExit) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = street.surfaceRaised, contentColor = street.text),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = Space.l, vertical = Space.s),
                ) {
                    Column(Modifier.padding(Space.m)) {
                        Text("Stuck?", color = street.hint, style = MaterialTheme.typography.titleSmall)
                        Text("A hint shows where to look without giving the answer away.")
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            TextButton(onClick = { nudgeDismissed = true }) { Text("Not now") }
                            TextButton(onClick = { openHints() }) { Text("Show a hint") }
                        }
                    }
                }
            }
            // The controls keep their place after the solve (hidden under the panel), so the
            // board does not jump.
            FlowRow(
                Modifier.fillMaxWidth().padding(horizontal = Space.m, vertical = Space.s)
                    .alpha(if (session.solved) 0f else 1f),
                horizontalArrangement = Arrangement.spacedBy(Space.s, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(Space.s),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                val live = !session.solved
                val h = Modifier.heightIn(min = Space.touch)
                OutlinedButton(onClick = { undo() }, enabled = live && session.taps > 0, modifier = h) { Text("Undo") }
                OutlinedButton(onClick = { reset() }, enabled = live && session.taps > 0, modifier = h) { Text("Restart") }
                if (hintsAllowed) {
                    val hintLabel = "Hint · ${progress.hints}"
                    val canHint = live && session.hintTier < Hints.MAX_TIER
                    if (showNudge) {
                        Button(onClick = { openHints() }, enabled = canHint, modifier = h) { Text(hintLabel) }
                    } else {
                        OutlinedButton(onClick = { openHints() }, enabled = canHint, modifier = h) { Text(hintLabel) }
                    }
                }
                FilterChip(
                    selected = showSplit, enabled = live,
                    onClick = { showSplit = !showSplit; feedback.toggle(showSplit) },
                    label = { Text("Shades") }, modifier = h,
                )
            }
        }

        AnimatedVisibility(
            visible = session.solved,
            enter = if (reduced) fadeIn(tween(0)) else
                slideInVertically(tween(Motion.LONG, delayMillis = 450, easing = Motion.enter)) { it / 3 } +
                    fadeIn(tween(Motion.LONG, delayMillis = 450)),
            exit = if (reduced) fadeOut(tween(0)) else fadeOut(tween(Motion.SHORT)),
            modifier = Modifier.align(Alignment.BottomCenter),
        ) {
            Card(
                colors = CardDefaults.cardColors(containerColor = street.surfaceRaised, contentColor = street.text),
                elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
                modifier = Modifier.fillMaxWidth().widthIn(max = 560.dp).padding(Space.l),
            ) {
                Column(
                    Modifier.fillMaxWidth().padding(Space.l).verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text("The street sleeps.", style = MaterialTheme.typography.titleLarge, color = street.lampLit,
                        modifier = Modifier.semantics { heading() })
                    Spacer(Modifier.height(Space.s))
                    solveSummary(session).forEach { Text(it, textAlign = TextAlign.Center) }
                    Spacer(Modifier.height(Space.m))
                    solvedPanel()
                }
            }
        }
    }

    if (hintMenu) {
        HintMenu(
            current = session.hintTier,
            left = progress.hints,
            onPick = { tier ->
                if (progress.spendHints(Hints.COST)) {
                    feedback.click()
                    session.hintTier = tier
                    onChanged()
                }
                hintMenu = false
            },
            onDismiss = { hintMenu = false },
        )
    }
}

/** Lets the player pick how much help they want. Hints already shown stay free. */
@Composable
private fun HintMenu(current: Int, left: Int, onPick: (Int) -> Unit, onDismiss: () -> Unit) {
    val street = LocalStreet.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Need help?") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(Space.s)) {
                Text(
                    if (left > 0) "You have $left hint${if (left == 1) "" else "s"}. Each one costs ${Hints.COST}."
                    else "No hints left. Put a new street to sleep to earn one.",
                    color = street.textDim,
                )
                for (tier in 1..Hints.MAX_TIER) {
                    val shown = tier <= current
                    OutlinedButton(
                        onClick = { onPick(tier) },
                        enabled = !shown && left >= Hints.COST,
                        modifier = Modifier.fillMaxWidth().heightIn(min = Space.touch),
                    ) {
                        Column(Modifier.fillMaxWidth().padding(vertical = Space.xs)) {
                            Text(Hints.tierNames[tier] + if (shown) " · showing" else "", style = MaterialTheme.typography.titleSmall)
                            Text(Hints.tierDetails[tier], style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } },
    )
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
    Row(horizontalArrangement = Arrangement.spacedBy(Space.s), modifier = Modifier.widthIn(max = 480.dp)) { content() }
}

private fun FocusRequester.tryRequest() {
    try {
        requestFocus()
    } catch (_: IllegalStateException) {
        // Not attached yet; keyboard focus is optional.
    }
}
