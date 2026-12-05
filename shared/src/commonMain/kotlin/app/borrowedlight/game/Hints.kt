package app.borrowedlight.game

import app.borrowedlight.engine.Board
import app.borrowedlight.engine.Solver

/**
 * The hint ladder reveals structure before answers, computed live from the current
 * position so it follows the player when they wander off.
 *  1. Split: focus on one shade's lights; only taps on the other shade reach them.
 *  2. One lantern that is in every shortest answer from here.
 *  3. Every tap needed in the focused half.
 *  4. Full answer (spoiler).
 */
data class HintView(
    val tier: Int,
    val message: String,
    /** Tiles to fade out, because they don't matter for the focused half. */
    val dimmed: Long = 0L,
    /** Tiles to ring as "tap here". */
    val ringed: Long = 0L,
    val focusShade: Int? = null,
)

object Hints {
    const val MAX_TIER = 4
    val tierNames = listOf("", "Split", "One lantern", "Half the answer", "Full answer")

    fun shadeName(shade: Int) = if (shade == 0) "pale" else "dark"

    fun view(board: Board, lit: Long, tier: Int): HintView? {
        if (tier <= 0 || lit == 0L) return null
        val mins = Solver.minimalSolutions(board.effects, lit)
            ?: return HintView(tier, "This position can't be cleared. Undo or reset.")
        val lit0 = (lit and board.shadeMask(0)).countOneBits()
        val lit1 = (lit and board.shadeMask(1)).countOneBits()
        // Focus on the half with fewer (but some) lights: the smaller sub-puzzle.
        val focus = when {
            lit0 == 0 -> 1
            lit1 == 0 -> 0
            lit0 <= lit1 -> 0
            else -> 1
        }
        val other = 1 - focus
        val focusLights = lit and board.shadeMask(focus)
        val reachers = board.shadeMask(other)
        val dimmed = board.fullMask and (focusLights or reachers).inv()
        val special = if (board.hasSpecialTiles) " The special lantern breaks this rule." else ""
        val splitMsg = if (lit0 == 0 || lit1 == 0) {
            "Every light sits on ${shadeName(focus)} cobbles, so only taps on ${shadeName(other)} cobbles matter.$special"
        } else {
            "Solve one half at a time. Lights on ${shadeName(focus)} cobbles are reached only by taps on ${shadeName(other)} cobbles.$special"
        }
        if (tier == 1) return HintView(1, splitMsg, dimmed = dimmed, focusShade = focus)

        val sol = mins.first()
        val inEvery = mins.fold(board.fullMask) { acc, s -> acc and s }
        if (tier == 2) {
            val preferred = inEvery and reachers
            val pick = if (preferred != 0L) preferred else inEvery
            if (pick == 0L) return HintView(2, "Several answers share no lantern. Try the split hint.", dimmed = dimmed, focusShade = focus)
            val one = pick.takeLowestOneBit()
            return HintView(2, "The ringed lantern is part of every shortest answer from here.", ringed = one)
        }
        if (tier == 3) {
            val half = sol and reachers
            val ring = if (half != 0L) half else sol
            return HintView(3, "These taps clear the lights on ${shadeName(focus)} cobbles. The rest is yours.", dimmed = dimmed, ringed = ring, focusShade = focus)
        }
        return HintView(4, "Spoiler: tap every ringed lantern, in any order. A ringed mark means tap it again to take it back.", ringed = sol)
    }
}
