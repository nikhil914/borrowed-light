package app.borrowedlight

import app.borrowedlight.engine.Analyzer
import app.borrowedlight.engine.LendRule
import app.borrowedlight.engine.Puzzle
import app.borrowedlight.engine.Solver
import app.borrowedlight.levels.Keepsakes
import app.borrowedlight.levels.Levels
import kotlin.math.pow
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** The post-game rule, the dimmest route and the keepsake colours. */
class GoalsTest {
    @Test
    fun lendRuleGoals() {
        val goals = Levels.all.associate { it.number to LendRule.embers(it.puzzle) }
        assertEquals(listOf(1, 2, 4, 5, 8), goals.filterValues { it == null }.keys.toList())
        assertEquals(listOf(54), goals.filterValues { it == 2 }.keys.toList())
    }

    @Test
    fun everyLendRuleGoalCanBeReached() {
        for (l in Levels.all) {
            val embers = LendRule.embers(l.puzzle) ?: continue
            val route = assertNotNull(listOf(400, 6000).firstNotNullOfOrNull { lendRoute(l.puzzle, embers, it) }, "level ${l.number}")
            var lit = l.puzzle.start
            for (i in route) {
                assertTrue(lit.countOneBits() > embers && (lit shr i) and 1L == 1L, "level ${l.number} taps a dark lantern")
                lit = lit xor l.puzzle.board.effects[i]
            }
            assertTrue(lit.countOneBits() <= embers, "level ${l.number}")
        }
    }

    private class Step(val left: Long, val lit: Long, val tap: Int, val from: Step?)

    /**
     * Beam search over what is left to tap for each possible set of last lights. Tapping a lit
     * lantern outside the answer adds it to what is left, which can light the one needed next.
     */
    private fun lendRoute(p: Puzzle, embers: Int, width: Int): List<Int>? {
        val e = p.board.effects
        val lasts = e.indices.flatMap { i ->
            if (embers == 1) listOf(1L shl i) else (0 until i).map { (1L shl i) or (1L shl it) }
        }
        var beam = lasts.flatMap { last -> Solver.allSolutions(e, p.start xor last).orEmpty() }.map { Step(it, p.start, -1, null) }
        val seen = beam.mapTo(HashSet()) { it.left to it.lit }
        repeat(80) {
            val next = mutableListOf<Step>()
            for (s in beam) for (i in e.indices) {
                if ((s.lit shr i) and 1L == 0L) continue
                val n = Step(s.left xor (1L shl i), s.lit xor e[i], i, s)
                if (n.lit.countOneBits() <= embers) return generateSequence(n) { it.from }.map { it.tap }.filter { it >= 0 }.toList().reversed()
                if (seen.add(n.left to n.lit)) next += n
            }
            beam = next.sortedBy { it.left.countOneBits() * 64 - (it.left and it.lit).countOneBits() }.take(width)
        }
        return null
    }

    @Test
    fun dimmestPeakMatchesEveryOrderTried() {
        for (l in Levels.all.filter { it.shortest <= 7 }) {
            val e = l.puzzle.board.effects
            fun lowest(left: Long, lit: Long): Int {
                if (left == 0L) return lit.countOneBits()
                return maxOf(lit.countOneBits(), e.indices.filter { (left shr it) and 1L == 1L }.minOf { lowest(left xor (1L shl it), lit xor e[it]) })
            }
            val expected = Solver.minimalSolutions(e, l.puzzle.start)!!.minOf { lowest(it, l.puzzle.start) }
            assertEquals(expected, Analyzer.dimmestPeak(l.puzzle), "level ${l.number}")
        }
    }

    @Test
    fun lateStreetsMustRiseAboveTheirStart() {
        for (l in Levels.all.drop(60)) assertTrue(Analyzer.dimmestPeak(l.puzzle)!! > l.puzzle.start.countOneBits(), "level ${l.number}")
    }

    @Test
    fun keepsakesCoverEveryChapterAndStayVisible() {
        assertEquals(Levels.all.map { it.chapter }.distinct(), Keepsakes.all.map { it.chapter })
        assertEquals(Keepsakes.all.size, Keepsakes.all.map { it.id }.distinct().size)
        // The cobbles from NightStreet and DayStreet, with and without shades.
        val nightCobbles = listOf(0xFF1D2639, 0xFF192132, 0xFF34456A, 0xFF10172A)
        val dayCobbles = listOf(0xFFE6DFD2, 0xFFDFD7C8, 0xFFF7F2EA, 0xFFC9BDA8)
        for (k in Keepsakes.all) {
            for (c in nightCobbles) assertTrue(contrast(k.night, c) >= 3.0, "${k.name} at night")
            for (c in dayCobbles) assertTrue(contrast(k.day, c) >= 3.0, "${k.name} by day")
        }
    }

    private fun contrast(a: Long, b: Long): Double {
        val x = luminance(a)
        val y = luminance(b)
        return (maxOf(x, y) + 0.05) / (minOf(x, y) + 0.05)
    }

    private fun luminance(argb: Long): Double {
        fun channel(shift: Int): Double {
            val v = ((argb shr shift) and 0xFF) / 255.0
            return if (v <= 0.04045) v / 12.92 else ((v + 0.055) / 1.055).pow(2.4)
        }
        return 0.2126 * channel(16) + 0.7152 * channel(8) + 0.0722 * channel(0)
    }
}
