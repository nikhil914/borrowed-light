package app.borrowedlight.daily

/**
 * Tonight's street streak. Days are epoch-day numbers. Only streets solved on their own
 * night count; archive solves do not.
 *
 * The player holds one free skip. A missed night uses it and the streak carries on.
 * Seven solved nights in a row earn it back. A miss with no skip left ends the streak.
 * Tonight never breaks a streak while it is still unsolved.
 */
data class Streak(val current: Int, val best: Int, val skipReady: Boolean, val skipUsedOn: Int?) {
    companion object {
        const val REFILL = 7

        fun of(solvedDays: Set<Int>, today: Int): Streak {
            val first = solvedDays.filter { it <= today }.minOrNull() ?: return Streak(0, 0, true, null)
            var current = 0
            var best = 0
            var skip = true
            var run = 0
            var skipUsedOn: Int? = null
            for (day in first..today) {
                when {
                    day in solvedDays -> {
                        current++
                        run++
                        if (run >= REFILL) skip = true
                        best = maxOf(best, current)
                    }
                    day == today -> Unit
                    skip && current > 0 -> {
                        skip = false
                        run = 0
                        skipUsedOn = day
                    }
                    else -> {
                        current = 0
                        run = 0
                        skip = true
                        skipUsedOn = null
                    }
                }
            }
            return Streak(current, best, skip, skipUsedOn)
        }
    }
}
