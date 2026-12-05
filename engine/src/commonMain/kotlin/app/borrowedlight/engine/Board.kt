package app.borrowedlight.engine

/** How far a lantern reaches when tapped. */
enum class TileKind {
    /** Lights its four orthogonal neighbours, never itself. */
    NORMAL,

    /** The bridge: reaches all eight neighbours, so it links the two checkerboard halves. */
    BRIDGE,

    /** The one lantern that controls itself: its four neighbours and itself. */
    SELF,
}

data class Tile(val row: Int, val col: Int, val kind: TileKind) {
    /** Checkerboard colour class, 0 or 1. Normal taps only reach the other class. */
    val shade: Int get() = (row + col) and 1
}

/**
 * A board shape. Tiles are indexed 0 until [size]; every bit mask in the engine uses
 * bit i for tile i, so boards are limited to 63 tiles.
 */
class Board(val rows: Int, val cols: Int, val tiles: List<Tile>) {
    val size: Int get() = tiles.size
    private val indexGrid = IntArray(rows * cols) { -1 }

    init {
        require(tiles.size in 1..63) { "Boards hold 1 to 63 tiles, got ${tiles.size}" }
        tiles.forEachIndexed { i, t ->
            require(t.row in 0 until rows && t.col in 0 until cols) { "Tile $t is outside the board" }
            require(indexGrid[t.row * cols + t.col] == -1) { "Two tiles at ${t.row},${t.col}" }
            indexGrid[t.row * cols + t.col] = i
        }
    }

    /** Index of the tile at (row, col), or -1 for a hole or off-board. */
    fun indexAt(row: Int, col: Int): Int =
        if (row in 0 until rows && col in 0 until cols) indexGrid[row * cols + col] else -1

    /** effects[i] = mask of tiles toggled by tapping tile i. */
    val effects: LongArray = LongArray(size) { i ->
        val t = tiles[i]
        var m = 0L
        val dirs = if (t.kind == TileKind.BRIDGE) ALL_DIRS else ORTHO_DIRS
        for ((dr, dc) in dirs) {
            val j = indexAt(t.row + dr, t.col + dc)
            if (j >= 0) m = m or (1L shl j)
        }
        if (t.kind == TileKind.SELF) m = m or (1L shl i)
        m
    }

    val fullMask: Long get() = if (size == 63) Long.MAX_VALUE else (1L shl size) - 1

    fun shadeMask(shade: Int): Long {
        var m = 0L
        tiles.forEachIndexed { i, t -> if (t.shade == shade) m = m or (1L shl i) }
        return m
    }

    val hasSpecialTiles: Boolean get() = tiles.any { it.kind != TileKind.NORMAL }

    companion object {
        private val ORTHO_DIRS = listOf(1 to 0, -1 to 0, 0 to 1, 0 to -1)
        private val ALL_DIRS = ORTHO_DIRS + listOf(1 to 1, 1 to -1, -1 to 1, -1 to -1)

        fun rectangle(rows: Int, cols: Int): Board =
            Board(rows, cols, List(rows * cols) { Tile(it / cols, it % cols, TileKind.NORMAL) })
    }
}

/** A board plus its starting lights. */
data class Puzzle(val board: Board, val start: Long) {
    /** Rows using the level notation; see [parsePuzzle]. */
    fun encode(lit: Long = start): List<String> = List(board.rows) { r ->
        buildString {
            for (c in 0 until board.cols) {
                val i = board.indexAt(r, c)
                if (i < 0) append('.') else {
                    val on = (lit shr i) and 1L == 1L
                    append(
                        when (board.tiles[i].kind) {
                            TileKind.NORMAL -> if (on) '#' else 'o'
                            TileKind.BRIDGE -> if (on) 'B' else 'b'
                            TileKind.SELF -> if (on) 'S' else 's'
                        }
                    )
                }
            }
        }
    }

    /** Compact one-line form, rows joined by '/', used by the editor and share codes. */
    fun code(): String = encode().joinToString("/")
}

/**
 * Parses level notation. One string per row:
 * '.' hole, 'o' dark lantern, '#' lit lantern,
 * 'b'/'B' bridge lantern dark/lit, 's'/'S' self-lighting lantern dark/lit.
 */
fun parsePuzzle(rows: List<String>): Puzzle {
    require(rows.isNotEmpty()) { "Empty puzzle" }
    val cols = rows.maxOf { it.length }
    val tiles = mutableListOf<Tile>()
    var lit = 0L
    rows.forEachIndexed { r, line ->
        line.forEachIndexed { c, ch ->
            val kind = when (ch) {
                '.', ' ' -> null
                'o', '#' -> TileKind.NORMAL
                'b', 'B' -> TileKind.BRIDGE
                's', 'S' -> TileKind.SELF
                else -> throw IllegalArgumentException("Unknown tile '$ch'")
            }
            if (kind != null) {
                if (ch == '#' || ch == 'B' || ch == 'S') lit = lit or (1L shl tiles.size)
                tiles += Tile(r, c, kind)
            }
        }
    }
    return Puzzle(Board(rows.size, cols, tiles), lit)
}

fun parsePuzzleCode(code: String): Puzzle = parsePuzzle(code.trim().split('/'))

internal fun Long.bitCount(): Int = this.countOneBits()

internal inline fun Long.forEachBit(action: (Int) -> Unit) {
    var m = this
    while (m != 0L) {
        val i = m.countTrailingZeroBits()
        action(i)
        m = m and (m - 1)
    }
}
