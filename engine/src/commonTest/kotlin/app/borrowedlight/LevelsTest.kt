package app.borrowedlight

import app.borrowedlight.engine.Analyzer
import app.borrowedlight.engine.TileKind
import app.borrowedlight.levels.Levels
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Locks in the property each level was chosen for (design research, revised 20-level arc). */
class LevelsTest {
    private val a = Levels.all.associate { it.number to Analyzer.analyze(it.puzzle) }

    @Test
    fun twentyLevelsAllSolvable() {
        assertEquals((1..20).toList(), Levels.all.map { it.number })
        a.forEach { (n, x) -> assertTrue(x.solvable, "level $n") }
    }

    @Test
    fun uniqueShortestEverywhereExceptTheTwoMultiAnswerLevels() {
        a.forEach { (n, x) -> if (n != 2) assertEquals(1, x.shortestCount, "level $n") }
        assertEquals(2, a.getValue(2).shortestCount) // either end works
        assertEquals(listOf(5, 11), a.getValue(16).solutionLengths) // two answers, one shorter
    }

    @Test
    fun squaresStayOffTheMainPath() {
        Levels.all.forEach { l ->
            val b = l.puzzle.board
            if (b.size == b.rows * b.cols) assertTrue(b.rows != b.cols || b.size == 1, "level ${l.number} is square")
        }
    }

    @Test
    fun earlyLevelsAreGentle() {
        for (n in listOf(1, 2, 3)) assertTrue(!a.getValue(n).relightForced, "level $n")
        assertTrue(!a.getValue(3).greedyFails)
    }

    @Test
    fun relightIsTaughtEarly() {
        assertTrue(a.getValue(4).relightForced)
        assertTrue(a.getValue(5).relightForced)
        assertTrue(a.getValue(5).greedyFails)
    }

    @Test
    fun splitLevelLightsOneShadeOnly() {
        val (s0, s1) = a.getValue(6).litByShade
        assertTrue(s0 == 0 || s1 == 0)
    }

    @Test
    fun alleysSolveByDeduction() {
        for (n in 8..10) assertEquals(1.0, a.getValue(n).deductionShare, "level $n")
    }

    @Test
    fun disguisedSetbacks() {
        for (n in listOf(12, 13, 14, 15, 17, 18, 19, 20)) {
            assertTrue(a.getValue(n).relightForced, "level $n relight")
            assertTrue(a.getValue(n).greedyFails, "level $n greedy")
        }
        assertTrue(a.getValue(13).temptingMoves.isNotEmpty())
    }

    @Test
    fun specialTilesAreNeeded() {
        for (n in listOf(14, 18, 20)) {
            val l = Levels.all[n - 1]
            val b = l.puzzle.board
            val special = b.tiles.indexOfFirst { it.kind != TileKind.NORMAL }
            assertTrue(special >= 0)
            assertTrue((a.getValue(n).shortestSolution shr special) and 1L == 1L, "level $n must use its special lantern")
        }
    }

    @Test
    fun mirrorAndCornerLevels() {
        assertTrue(Levels.all[16].rows.all { it == it.reversed() })
        assertTrue(Levels.all[17].rows == Levels.all[17].rows.reversed())
        val l19 = Levels.all[18].rows
        assertEquals("#oo", l19[0].take(3))
        assertEquals("ooo", l19[1].take(3))
    }
}
