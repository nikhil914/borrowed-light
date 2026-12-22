package app.borrowedlight.game

import app.borrowedlight.engine.Analysis
import app.borrowedlight.engine.Board
import app.borrowedlight.engine.Curation
import app.borrowedlight.engine.Generator
import app.borrowedlight.engine.Puzzle
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn
import kotlin.random.Random
import kotlin.time.Clock
import kotlin.time.ExperimentalTime

/**
 * "Tonight's street": one seeded puzzle per local date. Everyone gets the same board.
 * The board size and difficulty climb through the week, always on unique-answer rectangles.
 */
object Daily {
    data class Spec(val rows: Int, val cols: Int, val curation: Curation, val label: String)

    private val week = listOf(
        Spec(3, 4, Curation(taps = 3..5, shortest = 3..5), "Monday stroll"),
        Spec(4, 5, Curation(taps = 4..6, shortest = 4..6, relightForced = true), "Tuesday detour"),
        Spec(4, 5, Curation(taps = 5..8, shortest = 5..7, relightForced = true, greedyFails = true), "Midweek"),
        Spec(4, 6, Curation(taps = 6..9, shortest = 6..8, greedyFails = true), "Thursday lanes"),
        Spec(4, 6, Curation(taps = 7..10, shortest = 7..9, relightForced = true, greedyFails = true, minTempting = 1), "Friday market"),
        Spec(5, 6, Curation(taps = 8..11, shortest = 8..10, relightForced = true, greedyFails = true), "Saturday night"),
        Spec(6, 7, Curation(taps = 9..13, shortest = 9..12, relightForced = true, greedyFails = true), "Sunday avenue"),
    )

    @OptIn(ExperimentalTime::class)
    fun today(): LocalDate = Clock.System.todayIn(TimeZone.currentSystemDefault())

    fun specFor(date: LocalDate): Spec = week[date.dayOfWeek.ordinal]

    fun puzzleFor(date: LocalDate): Triple<Puzzle, Analysis, Spec> {
        val spec = specFor(date)
        val seed = date.toString().filter { it.isDigit() }.toLong()
        val (p, a) = Generator.generate(Board.rectangle(spec.rows, spec.cols), Random(seed), spec.curation)
        return Triple(p, a, spec)
    }

    const val STORE_LINK = "https://play.google.com/store/apps/details?id=app.borrowedlight"

    /**
     * Spoiler-free share card: one mark per tap, a lantern for each setback (a tap that
     * relit more than it cleared) and a dark moon for the rest. The board itself is never
     * shown, so the card can be posted before friends have played. [streak] is left out
     * below two nights and for archive solves.
     */
    fun shareText(
        date: LocalDate,
        spec: Spec,
        taps: Int,
        shortest: Int,
        setbacks: List<Boolean>,
        hints: Int,
        brightest: Int,
        dimmest: Int?,
        streak: Int = 0,
        archive: Boolean = false,
    ): String {
        val marks = setbacks.joinToString("") { if (it) "🏮" else "🌑" }
        val hintText = if (hints == 0) "no hints" else "hint ${hints}/${Hints.MAX_TIER}"
        return buildString {
            append("Borrowed Light · $date")
            if (archive) append(" (archive)")
            append("\n${spec.rows}×${spec.cols} · $taps taps (shortest $shortest) · $hintText\n$marks")
            append("\nBrightest moment: $brightest lit")
            if (dimmest != null) append(" (dimmest route $dimmest)")
            if (!archive && streak >= 2) append("\n🔥 $streak nights in a row")
            append("\n$STORE_LINK")
        }
    }
}
