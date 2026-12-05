package app.borrowedlight.game

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.borrowedlight.levels.Levels
import com.russhwolf.settings.MapSettings
import com.russhwolf.settings.Settings

/** Saved progress and preferences. */
class Progress(private val store: Settings = openStore()) {
    var solved: Set<Int> by mutableStateOf(
        store.getString(KEY_SOLVED, "").split(',').mapNotNull { it.toIntOrNull() }.toSet()
    )
        private set

    var sound by pref("sound", true)
    var reducedMotion by pref("reducedMotion", false)
    var highContrast by pref("highContrast", false)
    var alwaysShowSplit by pref("alwaysShowSplit", false)
    var litOnly by pref("litOnly", false)

    val allSolved: Boolean get() = solved.size >= Levels.all.size

    fun isUnlocked(level: Int): Boolean = level <= solved.size + Levels.UNLOCK_WINDOW || level in solved

    fun best(level: Int): Int? = store.getIntOrNull("best_$level")

    fun nextLevel(): Int = Levels.all.firstOrNull { it.number !in solved && isUnlocked(it.number) }?.number ?: 1

    fun recordSolve(level: Int, taps: Int) {
        solved = solved + level
        store.putString(KEY_SOLVED, solved.sorted().joinToString(","))
        val b = best(level)
        if (b == null || taps < b) store.putInt("best_$level", taps)
    }

    fun dailyResult(date: String): Int? = store.getIntOrNull("daily_$date")
    fun recordDaily(date: String, taps: Int) {
        val b = dailyResult(date)
        if (b == null || taps < b) store.putInt("daily_$date", taps)
    }

    private fun pref(key: String, default: Boolean) = object {
        var state = mutableStateOf(store.getBoolean(key, default))
        operator fun getValue(thisRef: Any?, p: Any?): Boolean = state.value
        operator fun setValue(thisRef: Any?, p: Any?, v: Boolean) {
            state.value = v
            store.putBoolean(key, v)
        }
    }

    private companion object {
        const val KEY_SOLVED = "solved"

        /**
         * Platform storage, or memory when it is unavailable (for example web storage
         * blocked inside a sandboxed frame). Progress then lasts for the session only.
         */
        fun openStore(): Settings = try {
            Settings().also {
                it.putString("probe", "1")
                it.remove("probe")
            }
        } catch (_: Throwable) {
            MapSettings()
        }
    }
}
