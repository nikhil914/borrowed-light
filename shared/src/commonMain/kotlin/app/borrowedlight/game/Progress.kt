package app.borrowedlight.game

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.borrowedlight.codes.HintCodes
import app.borrowedlight.daily.Streak
import app.borrowedlight.levels.Chapter
import app.borrowedlight.levels.Keepsake
import app.borrowedlight.levels.Keepsakes
import app.borrowedlight.levels.Levels
import com.russhwolf.settings.Settings
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus

/** Saved progress and preferences. */
class Progress(private val store: Store = openStore()) {
    var solved: Set<Int> by mutableStateOf(
        store.getString(KEY_SOLVED, "").split(',').mapNotNull { it.toIntOrNull() }.toSet()
    )
        private set

    var sound by pref("sound", true)
    var reducedMotion by pref("reducedMotion", false)
    var highContrast by pref("highContrast", false)
    var alwaysShowSplit by pref("alwaysShowSplit", false)
    var litOnly by pref("litOnly", false)
    var haptics by pref("haptics", true)

    /** "system", "dark" or "light". */
    var themeMode by stringPref("themeMode", "system")

    /** Id of the keepsake lantern colour in use, or empty for the usual amber. */
    var lanternId by stringPref("lantern", "")

    /** Extra text scale on top of the device's own: 100, 115 or 130 percent. */
    var textScalePercent by intPref("textScale", 100)

    /** True once the player has finished the how-to-play lesson. */
    var learned by pref("learned", false)

    /** Hints the player can still spend. Solving a new street or tonight's street earns one. */
    var hints by intPref("hints", STARTING_HINTS)
        private set

    fun spendHints(n: Int): Boolean {
        if (hints < n) return false
        hints -= n
        return true
    }

    sealed interface Redeem {
        data class Added(val hints: Int) : Redeem
        data object AlreadyUsed : Redeem
        data object Invalid : Redeem
    }

    /** Each code works once on this device. */
    fun redeem(code: String): Redeem {
        val digest = HintCodes.check(code) ?: return Redeem.Invalid
        val used = store.getString(KEY_REDEEMED, "").split(',').filter { it.isNotEmpty() }
        if (digest in used) return Redeem.AlreadyUsed
        store.putString(KEY_REDEEMED, (used + digest).joinToString(","))
        hints += HintCodes.HINTS_PER_CODE
        return Redeem.Added(HintCodes.HINTS_PER_CODE)
    }

    /** The street the player last opened, so Continue returns to it. */
    var lastLevel by intPref("lastLevel", 0)

    /** Set once the store review sheet has been offered, so it is never offered twice. */
    var reviewAsked by pref("reviewAsked", false)

    /** Bumped on every daily solve, so screens that show the streak recompute it. */
    var dailyVersion by mutableStateOf(0)
        private set

    val allSolved: Boolean get() = solved.size >= Levels.all.size

    fun isUnlocked(level: Int): Boolean = level <= solved.size + Levels.UNLOCK_WINDOW || level in solved

    fun best(level: Int): Int? = store.getIntOrNull("best_$level")

    fun hasShortest(level: Int): Boolean = level in solved && best(level) == Levels.all[level - 1].shortest

    fun hasDimmest(level: Int): Boolean = store.getBoolean("dimmest_$level", false)

    fun isAsleep(chapter: Chapter): Boolean = Levels.inChapter(chapter).all { it.number in solved }

    val keepsakes: List<Keepsake> get() = Keepsakes.all.filter { isAsleep(it.chapter) }

    fun nextLevel(): Int = Levels.all.firstOrNull { it.number !in solved && isUnlocked(it.number) }?.number ?: 1

    /** Where Continue goes: the street left half-done, otherwise the next unsolved one. */
    fun resumeLevel(): Int {
        val last = lastLevel
        return if (last in 1..Levels.all.size && last !in solved && inProgress(last).isNotEmpty()) last else nextLevel()
    }

    /** Taps made on an unsolved street, in order, so a half-done street survives a restart. */
    fun inProgress(level: Int): List<Int> =
        store.getString("taps_$level", "").split(',').mapNotNull { it.toIntOrNull() }

    fun saveInProgress(level: Int, taps: List<Int>) {
        store.putString("taps_$level", taps.joinToString(","))
        lastLevel = level
    }

    /** A night's street left half-done: its taps in order and the highest hint opened. */
    data class NightInProgress(val taps: List<Int>, val hintTier: Int)

    fun nightInProgress(date: String): NightInProgress? {
        val saved = store.getString("night_$date", "")
        if (saved.isEmpty()) return null
        val taps = saved.substringAfter(':').split(',').mapNotNull { it.toIntOrNull() }
        return NightInProgress(taps, saved.substringBefore(':').toIntOrNull() ?: 0)
    }

    fun saveNightInProgress(date: String, taps: List<Int>, hintTier: Int) {
        val untouched = taps.isEmpty() && hintTier == 0
        store.putString("night_$date", if (untouched) "" else "$hintTier:${taps.joinToString(",")}")
    }

    /** Returns the chapter this solve put to sleep, the first time its last street goes dark. */
    fun recordSolve(level: Int, taps: Int, dimmest: Boolean = false): Chapter? {
        val chapter = Levels.all[level - 1].chapter
        val wasAsleep = isAsleep(chapter)
        if (level !in solved) hints += 1
        solved = solved + level
        store.putString("taps_$level", "")
        store.putString(KEY_SOLVED, solved.sorted().joinToString(","))
        val b = best(level)
        if (b == null || taps < b) store.putInt("best_$level", taps)
        if (dimmest) store.putBoolean("dimmest_$level", true)
        return chapter.takeIf { !wasAsleep && isAsleep(it) }
    }

    /** Best taps for a night's street, whether solved on the night or later from the archive. */
    fun dailyResult(date: String): Int? =
        listOfNotNull(store.getIntOrNull("daily_$date"), store.getIntOrNull("archive_$date")).minOrNull()

    /**
     * [live] is true when the street was solved on its own night. Only those count for the
     * streak; archive solves are kept apart under their own key.
     */
    fun recordDaily(date: String, taps: Int, live: Boolean = true) {
        val key = if (live) "daily_$date" else "archive_$date"
        val b = store.getIntOrNull(key)
        if (dailyResult(date) == null) hints += 1
        if (b == null || taps < b) store.putInt(key, taps)
        store.putString("night_$date", "")
        dailyVersion++
    }

    fun streak(today: LocalDate): Streak {
        val t = today.toEpochDays().toInt()
        val days = (0..STREAK_LOOKBACK).mapNotNullTo(HashSet()) { back ->
            val d = today.minus(back, DateTimeUnit.DAY)
            if (store.getIntOrNull("daily_$d") != null) t - back else null
        }
        return Streak.of(days, t)
    }

    private fun pref(key: String, default: Boolean) = object {
        var state = mutableStateOf(store.getBoolean(key, default))
        operator fun getValue(thisRef: Any?, p: Any?): Boolean = state.value
        operator fun setValue(thisRef: Any?, p: Any?, v: Boolean) {
            state.value = v
            store.putBoolean(key, v)
        }
    }

    private fun stringPref(key: String, default: String) = object {
        var state = mutableStateOf(store.getString(key, default))
        operator fun getValue(thisRef: Any?, p: Any?): String = state.value
        operator fun setValue(thisRef: Any?, p: Any?, v: String) {
            state.value = v
            store.putString(key, v)
        }
    }

    private fun intPref(key: String, default: Int) = object {
        var state = mutableStateOf(store.getIntOrNull(key) ?: default)
        operator fun getValue(thisRef: Any?, p: Any?): Int = state.value
        operator fun setValue(thisRef: Any?, p: Any?, v: Int) {
            state.value = v
            store.putInt(key, v)
        }
    }

    private companion object {
        const val KEY_SOLVED = "solved"
        const val KEY_REDEEMED = "redeemed"
        const val STARTING_HINTS = 10
        const val STREAK_LOOKBACK = 400

        /**
         * Platform storage, or memory when it is unavailable (for example web storage
         * blocked inside a sandboxed frame). Progress then lasts for the session only.
         */
        fun openStore(): Store = try {
            val settings = Settings()
            settings.putString("probe", "1")
            settings.remove("probe")
            SettingsStore(settings)
        } catch (_: Throwable) {
            MemoryStore()
        }
    }
}

/** The few storage calls progress needs. */
interface Store {
    fun getString(key: String, default: String): String
    fun putString(key: String, value: String)
    fun getIntOrNull(key: String): Int?
    fun putInt(key: String, value: Int)
    fun getBoolean(key: String, default: Boolean): Boolean
    fun putBoolean(key: String, value: Boolean)
}

private class SettingsStore(private val s: Settings) : Store {
    override fun getString(key: String, default: String) = s.getString(key, default)
    override fun putString(key: String, value: String) = s.putString(key, value)
    override fun getIntOrNull(key: String) = s.getIntOrNull(key)
    override fun putInt(key: String, value: Int) = s.putInt(key, value)
    override fun getBoolean(key: String, default: Boolean) = s.getBoolean(key, default)
    override fun putBoolean(key: String, value: Boolean) = s.putBoolean(key, value)
}

internal class MemoryStore : Store {
    private val values = mutableMapOf<String, Any>()
    override fun getString(key: String, default: String) = values[key] as? String ?: default
    override fun putString(key: String, value: String) { values[key] = value }
    override fun getIntOrNull(key: String) = values[key] as? Int
    override fun putInt(key: String, value: Int) { values[key] = value }
    override fun getBoolean(key: String, default: Boolean) = values[key] as? Boolean ?: default
    override fun putBoolean(key: String, value: Boolean) { values[key] = value }
}
