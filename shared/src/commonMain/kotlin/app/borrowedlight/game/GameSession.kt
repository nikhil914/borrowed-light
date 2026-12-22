package app.borrowedlight.game

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.borrowedlight.engine.Analyzer
import app.borrowedlight.engine.Puzzle
import app.borrowedlight.engine.Solver

/** One tap (or undo) and what it changed, used for animation, sound and announcements. */
data class TapEvent(
    val seq: Int,
    val tile: Int,
    val toggled: Long,
    val before: Long,
    val after: Long,
    val undo: Boolean,
)

/**
 * State of one play-through. Taps commute, so the player's progress is really a set:
 * [marks] holds every tile tapped an odd number of times. Tapping a marked tile again
 * takes the tap back. [history] keeps time order for step-wise undo.
 * [embers] turns on the "Lend only what you have" rule: only lit lanterns can be tapped, and
 * the street sleeps once that many are left burning.
 */
class GameSession(val puzzle: Puzzle, val embers: Int? = null) {
    val litOnly: Boolean get() = embers != null
    val board get() = puzzle.board
    private val effects = puzzle.board.effects

    var lit by mutableStateOf(puzzle.start)
        private set
    var marks by mutableStateOf(0L)
        private set
    private val history = mutableStateListOf<Int>()

    /** For each tap in order: did it raise the light count (a setback)? */
    val setbacks = mutableStateListOf<Boolean>()

    /** Lanterns lit after each tap, in step with [history]. */
    private val brightness = mutableStateListOf<Int>()

    var lastEvent by mutableStateOf<TapEvent?>(null)
        private set
    private var seq = 0

    /** Highest hint tier the player opened (0 = none). */
    var hintTier by mutableStateOf(0)

    val taps: Int get() = history.size
    val solved: Boolean get() = lit.countOneBits() <= (embers ?: 0)
    val shortest: Int = Solver.minimalSolutions(effects, puzzle.start)?.first()?.countOneBits() ?: -1
    val kernel: Int = Solver.kernelDimension(effects)

    /** The most lanterns lit at any moment so far. Undo takes it back. */
    val brightest: Int get() = maxOf(puzzle.start.countOneBits(), brightness.maxOrNull() ?: 0)

    /** The lowest [brightest] a shortest answer allows. */
    val dimmest: Int? by lazy { if (litOnly) null else Analyzer.dimmestPeak(puzzle) }

    val tookDimmestRoute: Boolean
        get() = solved && !litOnly && taps == shortest && dimmest?.let { brightest <= it } == true

    fun isLit(i: Int) = (lit shr i) and 1L == 1L
    fun isMarked(i: Int) = (marks shr i) and 1L == 1L
    fun canTap(i: Int) = !solved && (!litOnly || isLit(i))

    fun tap(i: Int): TapEvent? {
        if (!canTap(i)) return null
        val before = lit
        lit = lit xor effects[i]
        marks = marks xor (1L shl i)
        history.add(i)
        setbacks.add(lit.countOneBits() > before.countOneBits())
        brightness.add(lit.countOneBits())
        return TapEvent(++seq, i, effects[i], before, lit, undo = false).also { lastEvent = it }
    }

    fun undo(): TapEvent? {
        if (history.isEmpty()) return null
        val i = history.removeAt(history.lastIndex)
        setbacks.removeAt(setbacks.lastIndex)
        brightness.removeAt(brightness.lastIndex)
        val before = lit
        lit = lit xor effects[i]
        marks = marks xor (1L shl i)
        return TapEvent(++seq, i, effects[i], before, lit, undo = true).also { lastEvent = it }
    }

    fun reset() {
        lit = puzzle.start
        marks = 0L
        history.clear()
        setbacks.clear()
        brightness.clear()
        lastEvent = null
    }

    /** Taps in the order they were made, for saving a half-done street. */
    val tapOrder: List<Int> get() = history.toList()

    /** Replays saved taps without animation, so a half-done street resumes where it was left. */
    fun restore(taps: List<Int>) {
        for (i in taps) {
            if (i !in effects.indices || solved) break
            if (tap(i) == null) break
        }
        lastEvent = null
    }

    /** Shortest click sets from the current position (tapping a marked tile undoes it). */
    fun remainingSolutions(): List<Long>? = Solver.minimalSolutions(effects, lit)
}
