package app.borrowedlight.engine

/**
 * Linear algebra over GF(2). Taps commute and a double tap cancels, so a solution is a
 * set of tiles: x solves lights b when the XOR of effects[i] over i in x equals b.
 */
class SolveResult(
    /** One click set that clears the board. */
    val particular: Long,
    /** Basis of the "quiet patterns": click sets that change nothing. */
    val kernel: List<Long>,
)

object Solver {
    /** Returns null when no click set clears [lights]. */
    fun solve(effects: LongArray, lights: Long): SolveResult? {
        val n = effects.size
        // Row j of A: which taps reach tile j.
        val rows = LongArray(n)
        val rhs = BooleanArray(n)
        for (i in 0 until n) effects[i].forEachBit { j -> rows[j] = rows[j] or (1L shl i) }
        for (j in 0 until n) rhs[j] = (lights shr j) and 1L == 1L

        val pivotCols = IntArray(n)
        var rank = 0
        for (col in 0 until n) {
            var p = -1
            for (k in rank until n) if ((rows[k] shr col) and 1L == 1L) { p = k; break }
            if (p < 0) continue
            rows[rank] = rows[p].also { rows[p] = rows[rank] }
            rhs[rank] = rhs[p].also { rhs[p] = rhs[rank] }
            for (k in 0 until n) {
                if (k != rank && (rows[k] shr col) and 1L == 1L) {
                    rows[k] = rows[k] xor rows[rank]
                    rhs[k] = rhs[k] xor rhs[rank]
                }
            }
            pivotCols[rank] = col
            rank++
        }
        for (k in rank until n) if (rhs[k]) return null

        var x = 0L
        var pivotMask = 0L
        for (r in 0 until rank) {
            pivotMask = pivotMask or (1L shl pivotCols[r])
            if (rhs[r]) x = x or (1L shl pivotCols[r])
        }
        val kernel = mutableListOf<Long>()
        for (f in 0 until n) {
            if ((pivotMask shr f) and 1L == 1L) continue
            var v = 1L shl f
            for (r in 0 until rank) if ((rows[r] shr f) and 1L == 1L) v = v or (1L shl pivotCols[r])
            kernel += v
        }
        return SolveResult(x, kernel)
    }

    fun kernelDimension(effects: LongArray): Int = solve(effects, 0L)!!.kernel.size

    /** Every click set that clears [lights], or null if unsolvable. Capped at 2^16 sets. */
    fun allSolutions(effects: LongArray, lights: Long, maxKernel: Int = 16): List<Long>? {
        val r = solve(effects, lights) ?: return null
        val k = r.kernel.take(maxKernel)
        return List(1 shl k.size) { bits ->
            var v = r.particular
            for (i in k.indices) if ((bits shr i) and 1 == 1) v = v xor k[i]
            v
        }
    }

    /** The shortest click sets (all of them, if several tie). */
    fun minimalSolutions(effects: LongArray, lights: Long): List<Long>? {
        val all = allSolutions(effects, lights) ?: return null
        val w = all.minOf { it.bitCount() }
        return all.filter { it.bitCount() == w }
    }

    fun apply(effects: LongArray, lights: Long, clicks: Long): Long {
        var b = lights
        clicks.forEachBit { b = b xor effects[it] }
        return b
    }
}
