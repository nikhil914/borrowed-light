package app.borrowedlight.engine

/**
 * Curation metrics from the design research: is the setback forced, does a greedy
 * player fail, and how much of the answer follows from simple forced deductions.
 */
data class Analysis(
    val solvable: Boolean,
    val tiles: Int,
    val lights: Int,
    val kernel: Int,
    /** Taps in the shortest solution. */
    val shortest: Int,
    /** How many different shortest click sets exist. */
    val shortestCount: Int,
    /** Every distinct solution length, ascending. */
    val solutionLengths: List<Int>,
    /** Every shortest solution, in every order, must raise the light count at some step. */
    val relightForced: Boolean,
    /** A player who always takes the biggest drop in lights cannot finish in [shortest] taps. */
    val greedyFails: Boolean,
    /** Taps that clear two or more lights at once but belong to no shortest solution. */
    val temptingMoves: List<Int>,
    /** Share of tiles whose tap/no-tap follows from unit propagation alone (0..1). */
    val deductionShare: Double,
    /** Lit tiles on shade 0 and shade 1. */
    val litByShade: Pair<Int, Int>,
    val shortestSolution: Long,
    /** Fewest taps that raise the light count, over every order of every shortest solution. */
    val setbacks: Int = 0,
    /** Fewest lights above the starting count the player must pass through on a shortest solution. */
    val climb: Int = 0,
)

object Analyzer {
    /** Above this many taps the order search is skipped (2^k states). */
    const val MAX_ORDER_TAPS = 16

    fun analyze(puzzle: Puzzle): Analysis = analyze(puzzle.board, puzzle.start)

    fun analyze(board: Board, lights: Long): Analysis {
        val e = board.effects
        val shade0 = (lights and board.shadeMask(0)).bitCount()
        val split = shade0 to (lights.bitCount() - shade0)
        val all = Solver.allSolutions(e, lights)
            ?: return Analysis(false, board.size, lights.bitCount(), Solver.kernelDimension(e), -1, 0,
                emptyList(), false, false, emptyList(), 0.0, split, 0L)
        val w = all.minOf { it.bitCount() }
        val mins = all.filter { it.bitCount() == w }
        val orders = mins.map { orderCost(e, lights, it) }
        return Analysis(
            solvable = true,
            tiles = board.size,
            lights = lights.bitCount(),
            kernel = Solver.kernelDimension(e),
            shortest = w,
            shortestCount = mins.size,
            solutionLengths = all.map { it.bitCount() }.distinct().sorted(),
            relightForced = mins.none { monotoneOrderExists(e, lights, it) },
            greedyFails = !greedySolves(e, lights, w),
            temptingMoves = temptingMoves(e, lights, mins),
            deductionShare = deductionShare(e, lights),
            litByShade = split,
            shortestSolution = mins.first(),
            setbacks = orders.minOf { it.first },
            climb = orders.minOf { it.second },
        )
    }

    /**
     * Over every order of [solution]'s taps: the fewest taps that raise the light count,
     * and the smallest peak above the starting count. Both are 0 past [MAX_ORDER_TAPS].
     */
    fun orderCost(effects: LongArray, lights: Long, solution: Long): Pair<Int, Int> {
        val clicks = buildList { solution.forEachBit { add(it) } }
        val k = clicks.size
        if (k > MAX_ORDER_TAPS) return 0 to 0
        val n = 1 shl k
        val count = IntArray(n)
        val states = LongArray(n)
        states[0] = lights
        for (j in 0 until k) for (m in 0 until (1 shl j)) states[m or (1 shl j)] = states[m] xor effects[clicks[j]]
        for (m in 0 until n) count[m] = states[m].bitCount()
        val rises = IntArray(n) { Int.MAX_VALUE }
        val peaks = IntArray(n) { Int.MAX_VALUE }
        rises[0] = 0
        peaks[0] = 0
        val base = count[0]
        for (m in 0 until n) {
            if (rises[m] == Int.MAX_VALUE) continue
            for (j in 0 until k) {
                if ((m shr j) and 1 == 1) continue
                val nm = m or (1 shl j)
                val r = rises[m] + if (count[nm] > count[m]) 1 else 0
                if (r < rises[nm]) rises[nm] = r
                val p = maxOf(peaks[m], count[nm] - base)
                if (p < peaks[nm]) peaks[nm] = p
            }
        }
        return rises[n - 1] to peaks[n - 1]
    }

    /**
     * The dimmest route: the fewest lanterns that must be lit at the brightest moment, over
     * every order of every shortest answer. Null when unsolvable or past [MAX_ORDER_TAPS].
     */
    fun dimmestPeak(puzzle: Puzzle): Int? {
        val e = puzzle.board.effects
        val mins = Solver.minimalSolutions(e, puzzle.start) ?: return null
        if (mins.first().bitCount() > MAX_ORDER_TAPS) return null
        return puzzle.start.bitCount() + mins.minOf { orderCost(e, puzzle.start, it).second }
    }

    /** Is there an order of [solution]'s taps in which the light count never rises? */
    fun monotoneOrderExists(effects: LongArray, lights: Long, solution: Long): Boolean {
        val clicks = buildList { solution.forEachBit { add(it) } }
        val k = clicks.size
        if (k > MAX_ORDER_TAPS) return true // too large to enumerate; report "not forced"
        val full = (1 shl k) - 1
        val seen = HashSet<Int>()
        var frontier = listOf(0 to lights)
        seen += 0
        while (frontier.isNotEmpty()) {
            val next = mutableListOf<Pair<Int, Long>>()
            for ((mask, state) in frontier) {
                if (mask == full) return true
                val c0 = state.bitCount()
                for (j in 0 until k) {
                    if ((mask shr j) and 1 == 1) continue
                    val nm = mask or (1 shl j)
                    if (nm in seen) continue
                    val ns = state xor effects[clicks[j]]
                    if (ns.bitCount() <= c0) {
                        seen += nm
                        next += nm to ns
                    }
                }
            }
            frontier = next
        }
        return false
    }

    /** Greedy player: always takes a move with the largest drop in lights (all ties explored). */
    fun greedySolves(effects: LongArray, lights: Long, limit: Int): Boolean {
        val memo = HashMap<Long, Int>() // state -> largest depth already known to fail
        fun go(state: Long, depth: Int): Boolean {
            if (state == 0L) return true
            if (depth == 0) return false
            val failed = memo[state]
            if (failed != null && failed >= depth) return false
            val c0 = state.bitCount()
            var best = Int.MIN_VALUE
            for (m in effects) best = maxOf(best, c0 - (state xor m).bitCount())
            if (best > 0) {
                for (m in effects) {
                    if (c0 - (state xor m).bitCount() == best && go(state xor m, depth - 1)) return true
                }
            }
            memo[state] = depth
            return false
        }
        return go(lights, limit)
    }

    fun temptingMoves(effects: LongArray, lights: Long, minimal: List<Long>): List<Int> {
        val c0 = lights.bitCount()
        return effects.indices.filter { i ->
            c0 - (lights xor effects[i]).bitCount() >= 2 && minimal.none { (it shr i) and 1L == 1L }
        }
    }

    /**
     * Unit propagation: tile j needs the taps on its reachers to sum to its light (mod 2).
     * When only one reacher is undecided, its value is forced.
     */
    fun deductionShare(effects: LongArray, lights: Long): Double {
        val n = effects.size
        val reachers = LongArray(n)
        for (i in 0 until n) effects[i].forEachBit { j -> reachers[j] = reachers[j] or (1L shl i) }
        var known = 0L
        var values = 0L
        var changed = true
        while (changed) {
            changed = false
            for (j in 0 until n) {
                val unknown = reachers[j] and known.inv()
                if (unknown.bitCount() == 1) {
                    val parity = ((lights shr j) and 1L).toInt() xor ((values and reachers[j]).bitCount() and 1)
                    val i = unknown.countTrailingZeroBits()
                    known = known or (1L shl i)
                    if (parity == 1) values = values or (1L shl i)
                    changed = true
                }
            }
        }
        return known.bitCount().toDouble() / n
    }
}
