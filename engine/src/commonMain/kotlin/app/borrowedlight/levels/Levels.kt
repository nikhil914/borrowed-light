package app.borrowedlight.levels

import app.borrowedlight.engine.Puzzle
import app.borrowedlight.engine.parsePuzzle

data class Chapter(val name: String, val blurb: String)

/**
 * One hand-picked level. [rows] uses the notation of [parsePuzzle].
 * [caption] is the level's one "solution sentence", shown under the title.
 */
data class Level(
    val number: Int,
    val title: String,
    val caption: String,
    val chapter: Chapter,
    val rows: List<String>,
) {
    val puzzle: Puzzle by lazy { parsePuzzle(rows) }
}

object Levels {
    val firstLanterns = Chapter("First Lanterns", "The switch never controls itself.")
    val theSquare = Chapter("The Square", "Small squares, overlapping reach.")
    val backAlleys = Chapter("Back Alleys", "Odd shapes, dead ends and chains.")
    val nightMarket = Chapter("Night Market", "The obvious move is a trap.")
    val longAvenue = Chapter("The Long Avenue", "Big streets, small truths.")

    /*
     * Every board was generated from all-off by tapping, then filtered with the solver
     * (see LevelsTest for the property each level is checked for).
     */
    val all: List<Level> = listOf(
        Level(1, "Next Door", "Tap the dark lantern beside the light, not the light itself.", firstLanterns,
            listOf("#o")),
        Level(2, "Either Side", "One light, two neighbours. Either one can reach it.", firstLanterns,
            listOf("o#o")),
        Level(3, "Wide Reach", "One tap reaches every neighbour. Tap a marked lantern again to take it back.", firstLanterns,
            listOf("###", "###")),
        Level(4, "Worse First", "The only way down starts by lighting one up.", theSquare,
            listOf("#oo", "ooo")),
        Level(5, "Again, Alone", "The same setback, a longer street.", theSquare,
            listOf("oooo", "#ooo")),
        Level(6, "Half a Street", "Look at the cobbles: taps on one shade only reach the other.", theSquare,
            listOf("o#o#", "oo#o", "o#o#")),
        Level(7, "Two Streets in One", "Solve each half on its own.", theSquare,
            listOf("o#oo", "#ooo", "#ooo")),
        Level(8, "The Lane", "A lit dead end has only one neighbour that can reach it.", backAlleys,
            listOf("oooo", "...o", "o#oo", "o...", "oooo")),
        Level(9, "Courtyard", "Start at the dead ends and follow the chain.", backAlleys,
            listOf("..#.#", "ooooo", ".ooo.", "oo.#o")),
        Level(10, "Crossings", "Chains meet in the middle.", backAlleys,
            listOf(".oooo", "..oo.", "ooooo", ".#oo.", ".o.#.")),
        Level(11, "The Diamond", "The two shades stay apart on any shape.", backAlleys,
            listOf("..##..", ".###o.", "#o#o#o", ".###o.", "..oo..")),
        Level(12, "Stairway", "When nothing helps, make it worse first.", backAlleys,
            listOf("ooo...", "##ooo.", ".##ooo", "...#oo")),
        Level(13, "The Wrong Key", "The tap that clears the most is not the one you need.", nightMarket,
            listOf("####o", "##oo#", "#####", "o#o#o")),
        Level(14, "The Bridge", "This lantern reaches all eight ways. It is where the halves meet.", nightMarket,
            listOf("ooooo", "o#b#o", "oo#o#", "o###o")),
        Level(15, "Odd and Even", "Each lantern is tapped once or not at all.", nightMarket,
            listOf("oo#o##", "oo####", "#####o", "o####o")),
        Level(16, "Two Answers", "This street has two answers. Find the shorter one.", nightMarket,
            listOf("ooo#o", "oo#o#", "#oo##")),
        Level(17, "Mirror", "What happens on the left happens on the right.", longAvenue,
            listOf("o#oo#o", "#o##o#", "######", "######")),
        Level(18, "Crossroads", "Split, bridge and setback, all at once.", longAvenue,
            listOf("#o##oo", "o###o#", "##B##o", "o###o#", "#o##oo")),
        Level(19, "Familiar Corner", "You have seen that corner before.", longAvenue,
            listOf("#ooooo#", "oooooo#", "ooo###o", "#####o#", "######o", "##o####")),
        Level(20, "The Last Lantern", "One lantern lights itself. The street can finally sleep.", longAvenue,
            listOf("###o#o", "###oo#", "#o#So#", "###ooo", "#####o")),
    )

    /** Levels unlock in a window, so a stuck player can always try another. */
    const val UNLOCK_WINDOW = 3
}
