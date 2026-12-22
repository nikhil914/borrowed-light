package app.borrowedlight.engine

/**
 * "Lend only what you have": only lit lanterns can be tapped. A tapped lantern stays lit
 * unless it lights itself, so most streets can never go fully dark under this rule. The
 * goal is to leave as few lanterns burning as the street allows.
 */
object LendRule {
    /**
     * How many lanterns to leave burning: one, or two where no single light can be reached.
     * Null when the street starts with a single light, because there is nothing left to do.
     */
    fun embers(puzzle: Puzzle): Int? {
        if (puzzle.start.bitCount() <= 1) return null
        val effects = puzzle.board.effects
        val oneLeft = effects.indices.any { last ->
            Solver.allSolutions(effects, puzzle.start xor (1L shl last)).orEmpty().any { keepsParity(puzzle, it) }
        }
        return if (oneLeft) 1 else 2
    }

    /**
     * On a street of normal lanterns, every tap on a lit one keeps this sum even: the tapped
     * lanterns, the neighbouring pairs among them, and those of them lit at the start. A set
     * of taps with an odd sum can clear the lights but never by lending only lit ones.
     */
    private fun keepsParity(puzzle: Puzzle, taps: Long): Boolean {
        if (puzzle.board.hasSpecialTiles) return true
        var pairs = 0
        taps.forEachBit { pairs += (puzzle.board.effects[it] and taps).bitCount() }
        return (taps.bitCount() + pairs / 2 + (puzzle.start and taps).bitCount()) % 2 == 0
    }
}
