package app.borrowedlight

import app.borrowedlight.engine.Analyzer
import app.borrowedlight.engine.Board
import app.borrowedlight.engine.Curation
import app.borrowedlight.engine.Generator
import app.borrowedlight.engine.Solver
import app.borrowedlight.engine.TileKind
import app.borrowedlight.engine.parsePuzzle
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class EngineTest {
    private fun gcd(a: Int, b: Int): Int = if (b == 0) a else gcd(b, a % b)

    @Test
    fun clickedTileNeverChanges() {
        val b = Board.rectangle(3, 3)
        b.effects.forEachIndexed { i, m -> assertEquals(0L, (m shr i) and 1L) }
        assertEquals(4, b.effects[4].countOneBits())
    }

    @Test
    fun kernelMatchesGcdFormula() {
        for (m in 1..7) for (n in 1..7) {
            assertEquals(gcd(m + 1, n + 1) - 1, Solver.kernelDimension(Board.rectangle(m, n).effects), "$m x $n")
        }
    }

    @Test
    fun bridgeAndSelfTilesKeepRectanglesUnique() {
        val bridge = parsePuzzle(listOf("ooooo", "ooboo", "ooooo", "ooooo"))
        assertEquals(TileKind.BRIDGE, bridge.board.tiles.first { it.row == 1 && it.col == 2 }.kind)
        assertEquals(8, bridge.board.effects[bridge.board.indexAt(1, 2)].countOneBits())
        val self = parsePuzzle(listOf("oooooo", "oooooo", "ooosoo", "oooooo", "oooooo"))
        val i = self.board.indexAt(2, 3)
        assertEquals(1L, (self.board.effects[i] shr i) and 1L)
        assertEquals(0, Solver.kernelDimension(self.board.effects))
    }

    @Test
    fun solverClearsAndReportsUnsolvable() {
        val p = parsePuzzle(listOf("#oo", "ooo"))
        val r = assertNotNull(Solver.solve(p.board.effects, p.start))
        assertEquals(0L, Solver.apply(p.board.effects, p.start, r.particular))
        // 3x3 has a 3-dimensional kernel, so only 1 in 8 patterns is reachable.
        val square = Board.rectangle(3, 3)
        val unsolvable = (1L until (1L shl 9)).count { Solver.solve(square.effects, it) == null }
        assertEquals(511 - 63, unsolvable)
    }

    @Test
    fun analysisFindsForcedRelight() {
        val a = Analyzer.analyze(parsePuzzle(listOf("#oo", "ooo")))
        assertTrue(a.relightForced)
        assertTrue(a.greedyFails)
        assertEquals(2, a.shortest)
        assertEquals(1, a.setbacks)
        assertEquals(1, a.climb)
        val easy = Analyzer.analyze(parsePuzzle(listOf("###", "###")))
        assertFalse(easy.relightForced)
        assertFalse(easy.greedyFails)
        assertEquals(0, easy.setbacks)
        assertEquals(0, easy.climb)
    }

    @Test
    fun generatorHonoursCuration() {
        val c = Curation(taps = 4..8, shortest = 5..8, relightForced = true, greedyFails = true)
        repeat(5) { seed ->
            val (p, a) = Generator.generate(Board.rectangle(4, 5), Random(seed), c)
            assertTrue(a.relightForced && a.greedyFails && a.shortest in 5..8 && a.shortestCount == 1, p.code())
        }
    }
}
