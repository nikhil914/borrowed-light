package app.borrowedlight.game

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.borrowedlight.levels.Levels
import com.russhwolf.settings.Settings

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

private class MemoryStore : Store {
    private val values = mutableMapOf<String, Any>()
    override fun getString(key: String, default: String) = values[key] as? String ?: default
    override fun putString(key: String, value: String) { values[key] = value }
    override fun getIntOrNull(key: String) = values[key] as? Int
    override fun putInt(key: String, value: Int) { values[key] = value }
    override fun getBoolean(key: String, default: Boolean) = values[key] as? Boolean ?: default
    override fun putBoolean(key: String, value: Boolean) { values[key] = value }
}
