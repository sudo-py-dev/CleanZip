package com.cleanfolder.app.office

import android.graphics.RectF
import kotlin.math.ceil

/** Where each row and column of a sheet stands. All of it is in dots, from the top and from where the reading begins. */
internal class GridSizes(
    val grid: Grid,
) {
    val shape = grid.shape

    /** Some empty ones more, or a small table would end in the middle of the screen. */
    val rows = maxOf(grid.rows, shape.merged.maxOfOrNull { it.bottom + 1 } ?: 0, MIN_ROWS).coerceAtMost(MOST_ROWS)
    val columns =
        maxOf(
            grid.columns,
            shape.merged.maxOfOrNull {
                it.right + 1
            } ?: 0,
            MIN_COLUMNS,
        ).coerceAtMost(MOST_COLUMNS)
    private val joined = shape.merged.flatMapTo(HashSet()) { it.top..minOf(it.bottom, MOST_ROWS) }
    private val starts = ends(columns) { shape.widths[it] ?: shape.width }
    private val tops = ends(rows) { shape.heights[it] ?: highOf(it) }
    val width = starts.last()
    val height = tops.last()

    private fun ends(
        count: Int,
        size: (Int) -> Float,
    ) = FloatArray(count + 1).also { all -> repeat(count) { all[it + 1] = all[it] + size(it) } }

    /** Excel does not always write how high a line is, and then the letters in it say it. */
    private fun highOf(row: Int): Float =
        grid
            .line(row)
            ?.all
            .orEmpty()
            .maxOfOrNull { (column, cell) ->
                val letters = cell.look.size * HIGH
                when {
                    row in joined && whole(row, column) != Area(row, column) -> letters
                    !cell.look.wraps && '\n' !in cell.text -> letters
                    else -> {
                        val room = start(column + 1) - start(column) - INSIDE * 2
                        val paint = Letters.paint(cell.look.size)
                        val lines =
                            cell.text.split('\n').sumOf {
                                ceil(
                                    paint.measureText(it) / Letters.FINE / room.coerceAtLeast(1f),
                                ).toInt().coerceAtLeast(1)
                            }
                        letters * lines.coerceAtMost(MOST_LINES)
                    }
                }
            }?.coerceAtLeast(shape.height) ?: shape.height

    fun start(column: Int) = starts[column.coerceIn(0, columns)]

    fun top(row: Int) = tops[row.coerceIn(0, rows)]

    fun columnAt(place: Float) = starts.at(place, columns)

    fun rowAt(place: Float) = tops.at(place, rows)

    private fun FloatArray.at(
        place: Float,
        count: Int,
    ) = binarySearch(place).let { if (it >= 0) it else -it - 2 }.coerceIn(0, count - 1)

    /** On the paper, where the left is the left also in a sheet that is read from the right. */
    fun box(area: Area): RectF {
        val (start, end) = start(area.left) to start(area.right + 1)
        val left = if (shape.isRtl) width - end else start
        return RectF(left, top(area.top), left + end - start, top(area.bottom + 1))
    }

    /** All cells that are one with this one. */
    fun whole(
        row: Int,
        column: Int,
    ) = shape.merged.firstOrNull { it.has(row, column) } ?: Area(row, column)

    companion object {
        /** Between a word and the line beside it. */
        const val INSIDE = 3f
        private const val HIGH = 1.36f
        private const val MIN_ROWS = 60
        private const val MIN_COLUMNS = 20
        private const val MOST_ROWS = 1_048_576
        private const val MOST_COLUMNS = 16_384
        private const val MOST_LINES = 27
    }
}
