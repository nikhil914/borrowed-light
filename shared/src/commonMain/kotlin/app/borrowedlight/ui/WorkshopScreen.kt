package app.borrowedlight.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.borrowedlight.engine.Analysis
import app.borrowedlight.engine.Analyzer
import app.borrowedlight.engine.Curation
import app.borrowedlight.engine.Generator
import app.borrowedlight.engine.Puzzle
import app.borrowedlight.engine.parsePuzzle
import app.borrowedlight.engine.parsePuzzleCode
import app.borrowedlight.game.Progress
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.random.Random

enum class PaintBrush(val label: String) { LIGHT("Light"), HOLE("Hole"), BRIDGE("Bridge"), SELF("Self") }

/** The workshop draft: a grid of level-notation characters. */
class WorkshopState {
    var rows by mutableStateOf(listOf("oooo", "o#oo", "oooo"))
    var brush by mutableStateOf(PaintBrush.LIGHT)

    val height get() = rows.size
    val width get() = rows.first().length

    fun resize(h: Int, w: Int) {
        rows = List(h) { r -> CharArray(w) { c -> rows.getOrNull(r)?.getOrNull(c) ?: 'o' }.concatToString() }
    }

    fun paint(r: Int, c: Int) {
        val ch = rows[r][c]
        val lit = ch == '#' || ch == 'B' || ch == 'S'
        val next = when (brush) {
            PaintBrush.LIGHT -> when (ch) { '.' -> '#'; 'o' -> '#'; '#' -> 'o'; 'b' -> 'B'; 'B' -> 'b'; 's' -> 'S'; else -> 's' }
            PaintBrush.HOLE -> if (ch == '.') 'o' else '.'
            PaintBrush.BRIDGE -> if (ch.lowercaseChar() == 'b') (if (lit) '#' else 'o') else (if (lit) 'B' else 'b')
            PaintBrush.SELF -> if (ch.lowercaseChar() == 's') (if (lit) '#' else 'o') else (if (lit) 'S' else 's')
        }
        rows = rows.mapIndexed { i, row -> if (i == r) row.substring(0, c) + next + row.substring(c + 1) else row }
    }

    fun clearLights() {
        rows = rows.map { it.replace('#', 'o').replace('B', 'b').replace('S', 's') }
    }

    /** The draft with every hole kept as a hole, or null if it has no lanterns. */
    fun puzzle(): Puzzle? = if (rows.all { row -> row.all { it == '.' } }) null else runCatching { parsePuzzle(rows) }.getOrNull()

    fun load(p: Puzzle) {
        rows = List(p.board.rows) { r -> p.encode()[r].padEnd(p.board.cols, '.') }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WorkshopScreen(state: WorkshopState, progress: Progress, onBack: () -> Unit, onPlay: (Puzzle) -> Unit) {
    val street = LocalStreet.current
    val feedback = rememberFeedback(progress)
    val puzzle = state.puzzle()
    var analysis by remember { mutableStateOf<Analysis?>(null) }
    var code by remember { mutableStateOf("") }
    var codeError by remember { mutableStateOf(false) }
    LaunchedEffect(state.rows) {
        analysis = puzzle?.let { p -> withContext(Dispatchers.Default) { Analyzer.analyze(p) } }
    }

    Column(Modifier.fillMaxSize()) {
        TopBar("Workshop", onBack, "Home")
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp)) {
            Text("Paint a street. The solver checks it as you go.", color = street.textDim)
            FlowRow(
                Modifier.padding(vertical = Space.s),
                horizontalArrangement = Arrangement.spacedBy(Space.l),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                Stepper("Rows", state.height,
                    canDown = state.height > 1,
                    canUp = state.height < 7 && (state.height + 1) * state.width <= 63,
                    onDown = { feedback.click(); state.resize(state.height - 1, state.width) },
                    onUp = { feedback.click(); state.resize(state.height + 1, state.width) })
                Stepper("Columns", state.width,
                    canDown = state.width > 1,
                    canUp = state.width < 8 && state.height * (state.width + 1) <= 63,
                    onDown = { feedback.click(); state.resize(state.height, state.width - 1) },
                    onUp = { feedback.click(); state.resize(state.height, state.width + 1) })
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PaintBrush.entries.forEach { b ->
                    FilterChip(selected = state.brush == b, onClick = { state.brush = b }, label = { Text(b.label) })
                }
            }
            WorkshopGrid(state, { feedback.click() }, Modifier.fillMaxWidth().heightIn(min = 160.dp, max = 420.dp).padding(vertical = 12.dp))
            Text(
                verdict(puzzle, analysis),
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
            FlowRow(Modifier.padding(vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { puzzle?.let(onPlay) },
                    enabled = puzzle != null && analysis?.solvable == true && puzzle.start != 0L,
                ) { Text("Play it") }
                OutlinedButton(onClick = {
                    val p = state.puzzle() ?: return@OutlinedButton
                    val (made, _) = Generator.generate(p.board, Random.Default,
                        Curation(taps = 3..8, shortest = 3..10, uniqueShortest = false), attempts = 300)
                    state.load(made)
                }, enabled = puzzle != null) { Text("Random lights") }
                OutlinedButton(onClick = { state.clearLights() }) { Text("Clear lights") }
            }
            Text("Share code", style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 8.dp))
            Text(puzzle?.code() ?: "-", color = street.mark)
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = code, onValueChange = { code = it; codeError = false },
                    label = { Text("Paste a code") }, singleLine = true, isError = codeError,
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = {
                    val p = runCatching { parsePuzzleCode(code) }.getOrNull()
                    if (p == null) codeError = true else { state.load(p); code = "" }
                }) { Text("Load") }
            }
            Text(
                "Notation: o dark, # lit, . hole, b/B bridge, s/S self-lighting. Rows separated by /.",
                color = street.textDim, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 6.dp),
            )
        }
    }
}

@Composable
private fun Stepper(name: String, value: Int, canDown: Boolean, canUp: Boolean, onDown: () -> Unit, onUp: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("$name $value", modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
        TextButton(
            onClick = onDown, enabled = canDown,
            modifier = Modifier.heightIn(min = Space.touch).semantics { contentDescription = "Fewer ${name.lowercase()}" },
        ) { Text("−") }
        TextButton(
            onClick = onUp, enabled = canUp,
            modifier = Modifier.heightIn(min = Space.touch).semantics { contentDescription = "More ${name.lowercase()}" },
        ) { Text("+") }
    }
}

@Composable
private fun WorkshopGrid(state: WorkshopState, onPaint: () -> Unit, modifier: Modifier) {
    // Holes are shown as faded lanterns so they can be painted back in.
    var lit = 0L
    var holes = 0L
    state.rows.forEachIndexed { r, row ->
        row.forEachIndexed { c, ch ->
            val i = r * state.width + c
            if (ch == '#' || ch == 'B' || ch == 'S') lit = lit or (1L shl i)
            if (ch == '.') holes = holes or (1L shl i)
        }
    }
    val kinds = state.rows.joinToString("") { it }
    val display = parsePuzzle(state.rows.map { row -> row.replace('.', 'o') })
    BoardView(
        board = display.board,
        look = BoardLook(lit = lit, hint = app.borrowedlight.game.HintView(0, "", dimmed = holes), reducedMotion = true),
        lastEvent = null,
        onTap = { i -> onPaint(); state.paint(i / state.width, i % state.width) },
        modifier = modifier,
        describe = { i ->
            val ch = kinds[i]
            val what = when (ch) { '.' -> "hole"; 'b', 'B' -> "bridge lantern"; 's', 'S' -> "self-lighting lantern"; else -> "lantern" }
            "Row ${i / state.width + 1}, column ${i % state.width + 1}, $what. Paint with ${state.brush.label}."
        },
    )
}

private fun verdict(p: Puzzle?, a: Analysis?): String {
    if (p == null) return "Add some lanterns."
    if (p.start == 0L) return "Light a few lanterns, or press Random lights."
    if (a == null) return "Checking…"
    if (!a.solvable) {
        return "Not solvable: no set of taps clears this. This shape has ${a.kernel} quiet pattern${if (a.kernel == 1) "" else "s"}, " +
            "so only 1 in ${1 shl a.kernel} light patterns can be cleared."
    }
    val answers = if (a.kernel == 0) "one answer" else "${1 shl a.kernel} answers"
    val parts = mutableListOf("Solvable in ${a.shortest} taps", answers)
    if (a.shortestCount > 1) parts += "${a.shortestCount} tie for shortest"
    if (a.setbacks > 1) parts += "needs ${a.setbacks} setbacks"
    else if (a.relightForced) parts += "needs a setback"
    if (a.climb > 0) parts += "climbs ${a.climb} above the start"
    if (a.greedyFails) parts += "greedy play fails"
    if (a.temptingMoves.isNotEmpty()) parts += "${a.temptingMoves.size} tempting wrong taps"
    return parts.joinToString(" · ") + "."
}
