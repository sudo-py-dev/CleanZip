package com.cleanfolder.app.office

/** One sheet. Rows and columns begin at 0. All sizes are in dots, of which an inch has 96, as on a screen of a phone. */
class Grid(
    val name: String,
    private val lines: Map<Int, GridLine>,
    val shape: GridShape,
    /** There was more, and it is left out. */
    val isCut: Boolean,
) {
    /** So many have something in them. */
    val rows = (lines.keys.maxOrNull() ?: -1) + 1
    val columns = lines.values.maxOfOrNull { it.columns } ?: 0

    fun at(
        row: Int,
        column: Int,
    ): GridCell? = lines[row]?.at(column)

    fun line(row: Int) = lines[row]

    /** As a table that other apps take too. */
    fun text(area: Area): String =
        (area.top..area.bottom).joinToString("\n") { row ->
            (area.left..area.right).joinToString("\t") { at(row, it)?.text.orEmpty().replace(BREAKS, " ") }
        }

    private companion object {
        val BREAKS = Regex("[\\t\\r\\n]+")
    }
}

/** What a sheet is besides its cells. */
class GridShape(
    val widths: Map<Int, Float> = emptyMap(),
    val heights: Map<Int, Float> = emptyMap(),
    val width: Float = WIDTH,
    val height: Float = HEIGHT,
    val merged: List<Area> = emptyList(),
    /** So many stay where they are while the others move. */
    val stillRows: Int = 0,
    val stillColumns: Int = 0,
    val isRtl: Boolean = false,
) {
    companion object {
        const val WIDTH = 64f
        const val HEIGHT = 20f
    }
}

/** Both ends belong to it. */
data class Area(
    val top: Int,
    val left: Int,
    val bottom: Int = top,
    val right: Int = left,
) {
    fun has(
        row: Int,
        column: Int,
    ) = row in top..bottom && column in left..right

    /** B2, or B2:D5. */
    val name get() = name(top, left) + if (top == bottom && left == right) "" else ":" + name(bottom, right)

    /** With all that lies between them. */
    operator fun plus(other: Area) =
        Area(minOf(top, other.top), minOf(left, other.left), maxOf(bottom, other.bottom), maxOf(right, other.right))

    companion object {
        private const val LETTERS = 26
        private val PLACE = Regex("\\$?([A-Z]{1,3})\\$?(\\d{1,7})")

        /** B2 or B2:D5. */
        fun of(name: String): Area? {
            val ends = name.split(':').map { place(it) ?: return null }
            val (top, left) = ends.first()
            val (bottom, right) = ends.last()
            return Area(minOf(top, bottom), minOf(left, right), maxOf(top, bottom), maxOf(left, right))
        }

        private fun place(name: String): Pair<Int, Int>? {
            val (letters, digits) = PLACE.matchEntire(name)?.destructured ?: return null
            val column = letters.fold(0) { sum, letter -> sum * LETTERS + (letter - 'A' + 1) } - 1
            return (digits.toInt() - 1).takeIf { it >= 0 }?.let { it to column }
        }

        /** 0 is A, and 26 is AA. */
        fun letters(column: Int): String {
            val before = column / LETTERS
            return (if (before > 0) letters(before - 1) else "") + ('A' + column % LETTERS)
        }

        fun name(
            row: Int,
            column: Int,
        ) = letters(column) + (row + 1)
    }
}

class GridCell(
    val text: String,
    val look: CellLook = CellLook.PLAIN,
    /** It stands at the end of its cell, if nothing else is said. */
    val isNumber: Boolean = false,
)

data class CellLook(
    val isBold: Boolean = false,
    val isItalic: Boolean = false,
    val isUnderlined: Boolean = false,
    /** In dots. */
    val size: Float = LETTERS,
    val color: Int? = null,
    val back: Int? = null,
    val side: Side? = null,
    /** Goes on below in the same cell. */
    val wraps: Boolean = false,
) {
    companion object {
        /** 11 points. */
        const val LETTERS = 14.67f
        val PLAIN = CellLook()
    }
}

/** One line, without its empty cells. */
class GridLine(
    private val places: IntArray,
    private val cells: List<GridCell>,
) {
    val columns get() = (places.lastOrNull() ?: -1) + 1
    val all get() = places.toList().zip(cells)

    fun at(column: Int): GridCell? = places.binarySearch(column).let { if (it >= 0) cells[it] else null }
}

/** Takes cell after cell, until there are more than a phone can hold. */
class GridMaker {
    private val lines = HashMap<Int, HashMap<Int, GridCell>>()
    private var count = 0 // why: it grows with each cell

    /** There was no room for one. */
    var isCut = false // why: the same
        private set

    fun add(
        row: Int,
        column: Int,
        cell: GridCell,
    ) {
        if (cell.text.isEmpty() && cell.look.back == null) return
        if (row !in 0 until MOST_ROWS || column !in 0 until MOST_COLUMNS || count >= MOST) {
            // Color without a word is no loss
            isCut = isCut || cell.text.isNotEmpty()
            return
        }
        val short = if (cell.text.length > LONGEST) GridCell(cell.text.take(LONGEST), cell.look) else cell
        if (lines.getOrPut(row) { HashMap() }.put(column, short) == null) count++
    }

    fun make(
        name: String,
        shape: GridShape,
    ): Grid {
        val all =
            lines.mapValues { (_, cells) ->
                val places = cells.keys.sorted()
                GridLine(places.toIntArray(), places.map(cells::getValue))
            }
        return Grid(name, all, shape, isCut)
    }

    companion object {
        private const val MOST = 400_000
        private const val MOST_ROWS = 1_048_576
        private const val MOST_COLUMNS = 16_384
        private const val LONGEST = 32_767
    }
}
