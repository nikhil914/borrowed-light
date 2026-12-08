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
    fun seventyLevelsAllSolvable() {
        assertEquals((1..70).toList(), Levels.all.map { it.number })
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
        for (n in listOf(8, 9, 10, 21, 22)) assertEquals(1.0, a.getValue(n).deductionShare, "level $n")
    }

    @Test
    fun disguisedSetbacks() {
        for (n in listOf(12, 13, 14, 15, 17, 18, 19, 20) + (22..25) + (27..70)) {
            assertTrue(a.getValue(n).relightForced, "level $n relight")
            assertTrue(a.getValue(n).greedyFails, "level $n greedy")
        }
        assertTrue(a.getValue(13).temptingMoves.isNotEmpty())
    }

    @Test
    fun specialTilesAreNeeded() {
        for (n in listOf(14, 18, 20) + (31..50) + listOf(64, 68, 69, 70)) {
            val b = Levels.all[n - 1].puzzle.board
            val special = b.tiles.indices.filter { b.tiles[it].kind != TileKind.NORMAL }
            assertTrue(special.isNotEmpty(), "level $n has no special lantern")
            for (i in special) {
                assertTrue((a.getValue(n).shortestSolution shr i) and 1L == 1L, "level $n must use every special lantern")
            }
        }
    }

    @Test
    fun harbourAndBeforeDawnAreOrdinaryStreets() {
        for (n in (21..30) + (61..70)) {
            if (n !in listOf(64, 68, 69, 70)) assertTrue(!Levels.all[n - 1].puzzle.board.hasSpecialTiles, "level $n")
        }
        val (s0, s1) = a.getValue(26).litByShade
        assertTrue(s0 == 0 || s1 == 0)
    }

    @Test
    fun canalStreetsHaveLongerAnswersToAvoid() {
        for (n in 51..60) {
            assertTrue(a.getValue(n).kernel > 0, "level $n")
            assertTrue(a.getValue(n).solutionLengths.size >= 2, "level $n")
        }
        assertEquals(listOf(11, 13), a.getValue(52).solutionLengths)
        assertEquals(listOf(12, 15), a.getValue(55).solutionLengths)
        assertEquals(14, a.getValue(60).shortest)
    }

    @Test
    fun lastStreetIsTheLongest() {
        assertEquals(16, a.getValue(70).shortest)
        a.forEach { (n, x) -> if (n != 70) assertTrue(x.shortest < 16, "level $n") }
        assertTrue(a.getValue(70).shortest <= Analyzer.MAX_ORDER_TAPS)
    }

    @Test
    fun laterStreetsKeepGettingHarder() {
        val chapters = Levels.all.drop(20).groupBy { it.chapter }.values.map { ls -> ls.map { it.number } }
        var lastOpener = 0
        for (ns in chapters) {
            val taps = ns.map { a.getValue(it).shortest }
            assertEquals(taps.sorted(), taps, "chapter of level ${ns.first()} gets easier somewhere")
            assertTrue(taps.first() >= lastOpener, "level ${ns.first()} opens easier than the chapter before")
            lastOpener = taps.first()
        }
    }

    @Test
    fun setbacksDeepenWithEachChapter() {
        for (n in (23..70) - 26) assertTrue(a.getValue(n).setbacks >= 2, "level $n needs two setbacks")
        for (n in listOf(40) + (47..50) + (56..70)) assertTrue(a.getValue(n).setbacks >= 3, "level $n needs three setbacks")
        for (n in 61..70) assertTrue(a.getValue(n).climb >= 1, "level $n must climb above its start")
        for (n in 66..70) assertEquals(4, a.getValue(n).setbacks, "level $n")
    }

    @Test
    fun mirrorAndCornerLevels() {
        assertTrue(Levels.all[16].rows.all { it == it.reversed() })
        assertTrue(Levels.all[17].rows == Levels.all[17].rows.reversed())
        for (n in listOf(29, 62, 67)) assertTrue(Levels.all[n - 1].rows.all { it == it.reversed() }, "level $n")
        val l19 = Levels.all[18].rows
        assertEquals("#oo", l19[0].take(3))
        assertEquals("ooo", l19[1].take(3))
    }
}
