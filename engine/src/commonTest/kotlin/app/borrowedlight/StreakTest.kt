package app.borrowedlight

import app.borrowedlight.daily.Streak
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class StreakTest {
    @Test
    fun emptyHistoryHasNoStreak() {
        val s = Streak.of(emptySet(), 100)
        assertEquals(0, s.current)
        assertTrue(s.skipReady)
    }

    @Test
    fun unsolvedTonightKeepsYesterdaysStreak() {
        assertEquals(3, Streak.of(setOf(97, 98, 99), 100).current)
        assertEquals(4, Streak.of(setOf(97, 98, 99, 100), 100).current)
    }

    @Test
    fun oneMissedNightUsesTheSkip() {
        val s = Streak.of(setOf(95, 96, 98, 99), 100)
        assertEquals(4, s.current)
        assertFalse(s.skipReady)
        assertEquals(97, s.skipUsedOn)
    }

    @Test
    fun secondMissWithoutSkipEndsTheStreak() {
        val s = Streak.of(setOf(90, 91, 93, 95, 96), 100)
        assertEquals(0, s.current)
        assertEquals(3, s.best)
        assertEquals(4, Streak.of(setOf(90, 91, 93, 95, 96, 98, 99), 100).current)
    }

    @Test
    fun sevenNightsEarnTheSkipBack() {
        val days = setOf(80, 82, 83, 84, 85, 86, 87, 88, 90, 91)
        val s = Streak.of(days, 92)
        assertEquals(10, s.current)
        assertFalse(s.skipReady)
        assertEquals(89, s.skipUsedOn)
    }
}
