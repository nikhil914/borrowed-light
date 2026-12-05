package app.borrowedlight.engine

import kotlin.random.Random

/** What a generated board must satisfy. Boards are always built from all-off by tapping. */
data class Curation(
    val taps: IntRange,
    val shortest: IntRange,
    val uniqueShortest: Boolean = true,
    val relightForced: Boolean? = null,
    val greedyFails: Boolean? = null,
    val minTempting: Int = 0,
)

object Generator {
    /**
     * Applies random taps to an all-off board and keeps the first result that passes
     * [curation]. Falls back to the best near-miss so the caller always gets a board.
     */
    fun generate(board: Board, random: Random, curation: Curation, attempts: Int = 4000): Pair<Puzzle, Analysis> {
        var fallback: Pair<Puzzle, Analysis>? = null
        repeat(attempts) {
            val k = curation.taps.random(random).coerceAtMost(board.size)
            val picks = (0 until board.size).shuffled(random).take(k)
            var lights = 0L
            for (i in picks) lights = lights xor board.effects[i]
            if (lights == 0L) return@repeat
            val a = Analyzer.analyze(board, lights)
            if (!a.solvable) return@repeat
            val ok = a.shortest in curation.shortest &&
                (!curation.uniqueShortest || a.shortestCount == 1) &&
                (curation.relightForced == null || a.relightForced == curation.relightForced) &&
                (curation.greedyFails == null || a.greedyFails == curation.greedyFails) &&
                a.temptingMoves.size >= curation.minTempting
            if (ok) return Puzzle(board, lights) to a
            if (fallback == null && a.shortest in curation.shortest) fallback = Puzzle(board, lights) to a
        }
        return fallback ?: run {
            var lights = 0L
            (0 until board.size).shuffled(random).take(curation.taps.first.coerceAtLeast(1)).forEach {
                lights = lights xor board.effects[it]
            }
            if (lights == 0L) lights = board.effects[0]
            Puzzle(board, lights) to Analyzer.analyze(board, lights)
        }
    }
}
