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
    val harbour = Chapter("The Harbour", "Longer streets, longer chains.")
    val oldTown = Chapter("Old Town", "Crooked lanes and bridges.")
    val clockTower = Chapter("Clock Tower", "Lanterns that answer to themselves.")
    val theCanal = Chapter("The Canal", "Many answers. One is shortest.")
    val beforeDawn = Chapter("Before Dawn", "The widest streets in town.")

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
        Level(21, "Pier", "Every dead end has one neighbour that can reach it. Start there.", harbour,
            listOf("o#oo...", "...#...", "...o#o#", "o.....#", "o#o#o##")),
        Level(22, "Fishbones", "Follow the chain in from the ends, even when it lights one up.", harbour,
            listOf("o.o.#.#", "ooo#ooo", ".#.#.o.")),
        Level(23, "Boardwalk", "A long, narrow street. The first tap that helps is not the right one.", harbour,
            listOf("o#ooo#o##", "oooo###oo")),
        Level(24, "Net Lofts", "Clearing two lights at once is often the wrong move.", harbour,
            listOf("#o#oo", "##ooo", "o##o#", "#oo#o")),
        Level(25, "The Slip", "Two arms joined at the foot. Work out how they share it.", harbour,
            listOf("#o..##", "o#..#o", "oo..o#", "o#oooo", "#o#o#o")),
        Level(26, "Low Tide", "Every light sits on one shade, so every tap sits on the other.", harbour,
            listOf("#o#ooo", "o#o#o#", "#o#ooo", "o#ooo#")),
        Level(27, "Warehouse Row", "The pillars split the street into lanes. The lanes still touch.", harbour,
            listOf("ooo##o", "#.#o.#", "oooo##", "o.o#.#", "oo#oo#")),
        Level(28, "Customs House", "Four tempting taps. None of them belong.", harbour,
            listOf("#oo#oo", "##o#oo", "#oo#o#", "o#oo#o")),
        Level(29, "Reflection", "The water mirrors the street. Mirror your taps.", harbour,
            listOf("o####o", "#oooo#", "#oooo#", "o#oo#o", "#o##o#")),
        Level(30, "Lighthouse", "Nine taps, and the light climbs before it falls.", harbour,
            listOf("o#oo#o", "#o##oo", "#ooo#o", "#o###o", "o####o")),
        Level(31, "Footbridge", "The bridge reaches all eight ways. You will need it.", oldTown,
            listOf("o##oo", "o#b##", "oo#oo", "oo#o#")),
        Level(32, "The Corner", "A bridge at the bend joins the two shades.", oldTown,
            listOf("o#o...", "oo#...", "###...", "#oBo#o", "#o#ooo")),
        Level(33, "Twin Courts", "Two courts and one bridge between them.", oldTown,
            listOf("o#o.#oo", "o#o.#oo", "##oboo#", "##o.##o")),
        Level(34, "The Arcade", "Two halls and a bridge across the middle.", oldTown,
            listOf("o#..#o", "o#..oo", "oob#oo", "#o..##", "#o..o#")),
        Level(35, "Market Cross", "Four lanes meet at the bridge.", oldTown,
            listOf("..oo..", "..#o..", "#obo##", "##oo#o", "..oo..", "..o#..")),
        Level(36, "Town Hall", "The steps below answer to the bridge above.", oldTown,
            listOf("#o#oooo", "#o#bo#o", "..ooo..", "..o##..", "..#o#..")),
        Level(37, "Crooked Stair", "One bridge halfway up a winding stair.", oldTown,
            listOf("#oo....", "oooo...", ".#B##..", "..#o#o.", "...o#oo", "....##o")),
        Level(38, "Two Bridges", "Each bridge joins the halves. This street needs both.", oldTown,
            listOf("oo##oo", "oB#ooo", "o#####", "oooob#", "oo#oo#")),
        Level(39, "Cloister", "Pillars, two bridges and a courtyard.", oldTown,
            listOf("ooo##o", "#.Bo.#", "ooo#oo", "#.#B.#", "oooooo")),
        Level(40, "Old Town Gate", "The biggest street yet. Find what the bridges must do first.", oldTown,
            listOf("o#o###o", "o#o#oo#", "#obo###", "#o#ob#o", "#o#oo#o", "o##oo#o")),
        Level(41, "Pendulum", "This lantern lights itself. Count it as its own neighbour.", clockTower,
            listOf("oo##", "oso#", "oo#o")),
        Level(42, "Clockface", "A tap on the self-lighting lantern flips five lanterns, not four.", clockTower,
            listOf("#o##o", "o#oso", "o##o#", "ooo##")),
        Level(43, "Cogwheel", "The heart of the courtyard answers to itself.", clockTower,
            listOf("ooo##o", "o.#o.o", "o#s#o#", "o.##.o", "oo#o#o")),
        Level(44, "Escapement", "Two lanterns that light themselves, one at each end of the stair.", clockTower,
            listOf("o#o....", "#S#o...", ".ooo#..", "..#ooo.", "...ooS#", "....ooo")),
        Level(45, "Hour and Minute", "One self-lighting lantern is lit, one is dark. Both are tapped.", clockTower,
            listOf("o#S#oo", "oooo##", "ooo#oo", "#o#s#o")),
        Level(46, "The Dial", "Everything turns around the centre.", clockTower,
            listOf("...#...", "..o#o..", ".#oo##.", "oooso#o", ".o#ooo.", "..###..", "...#...")),
        Level(47, "Counterweights", "Two self-lighting lanterns, balanced across the street.", clockTower,
            listOf("##o#o#", "oo##so", "o##o#o", "#soo#o", "ooo#o#")),
        Level(48, "Gears", "A bridge and a self-lighting lantern. Both are part of the answer.", clockTower,
            listOf("o#oo##", "#booo#", "##ooSo", "#ooo#o")),
        Level(49, "Mainspring", "The bridge and the self-lighting lantern stand side by side.", clockTower,
            listOf("#o####", "#ooooo", "#oSBoo", "ooo#o#", "ooooo#")),
        Level(50, "Striking the Hour", "Every kind of lantern on one street.", clockTower,
            listOf("#S#.oo#", "o#o.#oo", "ooob##o", "##o.os#")),
        Level(51, "Ferry", "This street has more than one answer. Find the shortest.", theCanal,
            listOf("o#oo#", "o##o#")),
        Level(52, "Lock Gate", "Two answers. The long one wastes two taps.", theCanal,
            listOf("#ooo#", "o#o#o", "o#ooo")),
        Level(53, "Twin Basins", "Many answers, but only one takes five taps.", theCanal,
            listOf("oo..##", "oo..#o", "##oooo", "##..o#", "##..oo")),
        Level(54, "Towpath", "The long way takes nine taps. The short way takes six.", theCanal,
            listOf("#oo.##o", "##o.oo#", "##oo#o#", "#oo.o#o")),
        Level(55, "Boathouse", "Some taps cancel each other out. Leave them out.", theCanal,
            listOf("ooo...", "ooo...", "##o...", "#ooo##", "oo#o##")),
        Level(56, "Narrowboat", "A thin street with room for detours. Skip them.", theCanal,
            listOf("oo##o##", "#oooo##", "o#ooooo")),
        Level(57, "Water Cross", "Four arms, many answers, one shortest.", theCanal,
            listOf("..##..", "..oo..", "oo#o#o", "##o#oo", "..oo..", "..o#..")),
        Level(58, "Pump House", "The tower hides a quiet pattern. Taps there can undo each other.", theCanal,
            listOf("oo#o#o#", "oo##o##", "..#oo..", "..##o..", "..#oo..")),
        Level(59, "Quayside", "A wide street full of quiet patterns. Do not tap what cancels.", theCanal,
            listOf("o##o##oo", "ooo#oooo", "o##oooo#", "##o#o###", "oo#o##o#")),
        Level(60, "Canal Basin", "So many answers. Look for the one with ten taps.", theCanal,
            listOf("#####oooo", "###ooooo#", "##oooo#oo", "#oooo##oo")),
        Level(61, "Night Shift", "The widest streets in town. Split it by shade first.", beforeDawn,
            listOf("#ooo#oo", "o#ooooo", "#ooooo#", "o#o#o#o", "#####oo", "#oo###o")),
        Level(62, "Still Water", "A mirror again, on a wider street.", beforeDawn,
            listOf("#o#o#o#", "o##o##o", "o#ooo#o", "oo#o#oo", "oo#o#oo", "##ooo##")),
        Level(63, "Rooftops", "Eight tempting taps. Trust the shades, not the count.", beforeDawn,
            listOf("##o###oo", "#oo###oo", "o###oooo", "o#o#o#o#", "oo#o#ooo", "##o#o#oo")),
        Level(64, "Bell Tower", "One bridge in a big street. It is in the answer.", beforeDawn,
            listOf("oooo#ooo", "####ooo#", "o#oB####", "#o###ooo", "#oooo#oo", "oo#o#ooo")),
        Level(65, "Long Shadows", "Nine lanterns wide. Work in from the edges.", beforeDawn,
            listOf("###ooo###", "o#o#o####", "#oo#ooo#o", "##ooooo#o", "#o#oo#oo#", "##oo#o#oo")),
        Level(66, "Chimneys", "Fifty-six lanterns, thirteen taps.", beforeDawn,
            listOf("oooooooo", "ooo###o#", "oo#####o", "oooo##oo", "o####oo#", "#oo##oo#", "o#o###oo")),
        Level(67, "Morning Bell", "One lantern lights itself, deep in the street.", beforeDawn,
            listOf("#oooo##o#", "##ooooo#o", "##oo#o##o", "##o#S##oo", "oooooo###", "o#o#o#o#o")),
        Level(68, "Dewfall", "Mirrored and seven rows deep. Solve one half and copy it.", beforeDawn,
            listOf("oo#oo#oo", "##o##o##", "###oo###", "##oooo##", "##o##o##", "oooooooo", "oo#oo#oo")),
        Level(69, "Cockcrow", "A bridge and a self-lighting lantern, far apart.", beforeDawn,
            listOf("ooo####o", "##oo##o#", "oobo####", "o##o#o##", "oo#oosoo", "#oo#o#oo", "o#o#oooo")),
        Level(70, "The Whole Town", "The last lantern sits at the heart of town. Then everyone can sleep.", beforeDawn,
            listOf("##ooo#ooo", "o##ooo#o#", "##o###ooo", "#o##s##o#", "o#oo##oo#", "#ooo#oo#o", "ooo#o#oo#")),
    )

    /** Levels unlock in a window, so a stuck player can always try another. */
    const val UNLOCK_WINDOW = 3
}
