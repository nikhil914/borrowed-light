package app.borrowedlight.levels

/**
 * A lantern colour kept for putting a whole chapter to sleep. [night] and [day] are ARGB
 * values for the two themes, each at least 3:1 against every cobble.
 */
data class Keepsake(val id: String, val name: String, val chapter: Chapter, val night: Long, val day: Long)

object Keepsakes {
    val all: List<Keepsake> = listOf(
        Keepsake("candle", "Candle", Levels.firstLanterns, 0xFFF6E27A, 0xFF7A6300),
        Keepsake("rose", "Rose", Levels.theSquare, 0xFFFF9DB0, 0xFFB0304F),
        Keepsake("copper", "Copper", Levels.backAlleys, 0xFFFF9A6B, 0xFFA8431A),
        Keepsake("violet", "Violet", Levels.nightMarket, 0xFFC9A6FF, 0xFF6B45B5),
        Keepsake("moon", "Moon", Levels.longAvenue, 0xFFDCE6FF, 0xFF3C4FA8),
        Keepsake("sea", "Sea", Levels.harbour, 0xFF7FC8FF, 0xFF1F6AA8),
        Keepsake("moss", "Moss", Levels.oldTown, 0xFFB5E37A, 0xFF4F6F14),
        Keepsake("brass", "Brass", Levels.clockTower, 0xFFE3BE4F, 0xFF7C5D0A),
        Keepsake("reed", "Reed", Levels.theCanal, 0xFF74E0CF, 0xFF0E6E66),
        Keepsake("dawn", "Dawn", Levels.beforeDawn, 0xFFFFB3D9, 0xFFA3307C),
    )

    fun of(chapter: Chapter): Keepsake = all.first { it.chapter == chapter }

    fun byId(id: String): Keepsake? = all.firstOrNull { it.id == id }
}
