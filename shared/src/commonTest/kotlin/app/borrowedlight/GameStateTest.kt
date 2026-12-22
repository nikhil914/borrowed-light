package app.borrowedlight

import app.borrowedlight.engine.LendRule
import app.borrowedlight.engine.parsePuzzle
import app.borrowedlight.game.GameSession
import app.borrowedlight.game.Hints
import app.borrowedlight.game.MemoryStore
import app.borrowedlight.game.Progress
import app.borrowedlight.levels.Levels
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class GameStateTest {
    @Test
    fun undoTakesBackTheBrightestMoment() {
        // Street 4. Its answer is tiles 1 and 5.
        val s = GameSession(parsePuzzle(listOf("#oo", "ooo")))
        assertEquals(1, s.brightest)
        s.tap(4)
        assertEquals(4, s.brightest)
        s.undo()
        assertEquals(1, s.brightest)
        s.tap(1); s.tap(5)
        assertTrue(s.solved && s.tookDimmestRoute)
        assertEquals(2, s.brightest)
    }

    @Test
    fun brighterOrderMissesTheDimmestRoute() {
        val s = GameSession(parsePuzzle(listOf("#oo", "ooo")))
        s.tap(5); s.tap(1)
        assertTrue(s.solved && s.taps == s.shortest)
        assertFalse(s.tookDimmestRoute)
    }

    @Test
    fun lendRuleEndsWithOneLanternBurning() {
        val puzzle = Levels.all[2].puzzle
        val s = GameSession(puzzle, LendRule.embers(puzzle))
        val random = Random(4)
        while (!s.solved && s.taps < 2000) s.tap((0 until s.board.size).filter { s.canTap(it) }.random(random))
        assertTrue(s.solved)
        assertEquals(1, s.lit.countOneBits())
    }

    @Test
    fun chapterEndsOnceAndKeepsItsColour() {
        val p = Progress(MemoryStore())
        assertNull(p.recordSolve(1, 1))
        assertNull(p.recordSolve(2, 1))
        assertTrue(p.keepsakes.isEmpty())
        assertEquals(Levels.firstLanterns, p.recordSolve(3, 4))
        assertNull(p.recordSolve(3, 2))
        assertEquals(listOf("candle"), p.keepsakes.map { it.id })
        assertTrue(p.hasShortest(3))
    }

    @Test
    fun marksSurviveARestart() {
        val store = MemoryStore()
        Progress(store).recordSolve(17, 10, dimmest = true)
        Progress(store).recordSolve(17, 14)
        assertTrue(Progress(store).hasDimmest(17) && Progress(store).hasShortest(17))
    }

    @Test
    fun smallHintIsFreeWithNoneLeft() {
        val p = Progress(MemoryStore())
        assertTrue(p.spendHints(p.hints))
        assertTrue(p.spendHints(Hints.cost(1)))
        assertEquals(0, p.hints)
        assertFalse(p.spendHints(Hints.cost(2)))
    }
}
