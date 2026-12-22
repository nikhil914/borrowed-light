package app.borrowedlight.game

import app.borrowedlight.engine.Board
import app.borrowedlight.engine.Solver

/**
 * Three hints, each telling more than the last, computed live from the current
 * position so they follow the player when they wander off.
 *  1. Small hint: which lights to look at first, and which lanterns can reach them.
 *  2. Idea: one lantern that is in every shortest answer from here.
 *  3. Full hint: every tap that is left (spoiler).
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
    const val MAX_TIER = 3
    val tierNames = listOf("", "Small hint", "Idea", "Full hint")
    val tierDetails = listOf(
        "",
        "Shows which lights to look at first.",
        "Rings one lantern you should tap.",
        "Rings every tap that is left. Spoils the street.",
    )

    /** What opening a hint takes from the player's hints. The small hint is always free. */
    fun cost(tier: Int): Int = if (tier <= 1) 0 else 1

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
        val special = if (board.hasSpecialTiles) " The special lantern follows its own rule." else ""
        val splitMsg = if (lit0 == 0 || lit1 == 0) {
            "Only the lanterns that are not faded can reach these lights. Every light sits on ${shadeName(focus)} cobbles, so tap ${shadeName(other)} ones.$special"
        } else {
            "Start with the lights that are not faded. Only ${shadeName(other)} cobbles can reach them, so the faded lanterns can wait.$special"
        }
        if (tier == 1) return HintView(1, splitMsg, dimmed = dimmed, focusShade = focus)

        val sol = mins.first()
        val inEvery = mins.fold(board.fullMask) { acc, s -> acc and s }
        if (tier == 2) {
            val preferred = inEvery and reachers
            val pick = if (preferred != 0L) preferred else inEvery
            val one = (if (pick != 0L) pick else sol).takeLowestOneBit()
            return HintView(2, "Tap the ringed lantern. It is part of the shortest answer from here.", ringed = one)
        }
        return HintView(3, "Tap every ringed lantern, in any order. Already tapped one by mistake? Tap it again to take it back.", ringed = sol)
    }
}
