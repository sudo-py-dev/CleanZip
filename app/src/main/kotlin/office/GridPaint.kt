package com.cleanfolder.app.office

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.text.StaticLayout
import android.util.LruCache
import androidx.core.graphics.withClip

/** Draws the cells of a sheet in its dots, for the screen and for the printer. */
internal class GridPaint(
    private val sizes: GridSizes,
    private val ink: PaperInk,
) {
    private class Laid(
        val layout: StaticLayout,
        val width: Float,
        val height: Float,
    )

    private val grid = sizes.grid
    private val isRtl = sizes.shape.isRtl
    private val laid = LruCache<Long, Laid>(KEPT)
    private val fill = Paint()
    private val line =
        Paint().apply {
            color = ink.line
            style = Paint.Style.STROKE
        }

    /** What of [area] can be seen. */
    fun draw(
        canvas: Canvas,
        area: Area,
        found: (row: Int, column: Int) -> Int? = { _, _ -> null },
    ) {
        val merged = sizes.shape.merged.filter { it.meets(area) }
        lines(canvas, area)
        val cells =
            (area.top..area.bottom).flatMap { row ->
                cellsOf(row, area).filter { (_, at, _) -> merged.none { it.has(row, at) } }
            }
        cells.forEach { (row, column, cell) -> back(canvas, Area(row, column), cell, found(row, column)) }
        merged.forEach { whole ->
            val cell = grid.at(whole.top, whole.left)
            fill.color = cell?.look?.back?.let(ink::of) ?: ink.paper
            canvas.drawRect(sizes.box(whole), fill)
            canvas.drawRect(sizes.box(whole), line)
            if (cell != null) {
                back(canvas, whole, cell, found(whole.top, whole.left))
                write(canvas, whole, cell)
            }
        }
        cells.forEach { (row, column, cell) -> write(canvas, Area(row, column), cell) }
    }

    private fun lines(
        canvas: Canvas,
        area: Area,
    ) {
        val all = sizes.box(area)
        (area.top..area.bottom + 1).forEach { canvas.drawLine(all.left, sizes.top(it), all.right, sizes.top(it), line) }
        (area.left..area.right + 1).forEach {
            val x = if (isRtl) sizes.width - sizes.start(it) else sizes.start(it)
            canvas.drawLine(x, all.top, x, all.bottom, line)
        }
    }

    /** Also the nearest one before them, because its words can go over to here. */
    private fun cellsOf(
        row: Int,
        area: Area,
    ): List<Triple<Int, Int, GridCell>> {
        val line = grid.line(row) ?: return emptyList()
        val before = (area.left - 1 downTo maxOf(0, area.left - FAR)).firstOrNull { line.at(it) != null }
        val after = (area.right + 1..area.right + FAR).firstOrNull { line.at(it) != null }
        return (listOfNotNull(before) + (area.left..area.right) + listOfNotNull(after))
            .mapNotNull { column -> line.at(column)?.let { Triple(row, column, it) } }
    }

    private fun back(
        canvas: Canvas,
        area: Area,
        cell: GridCell,
        found: Int?,
    ) {
        listOfNotNull(cell.look.back?.let(ink::of), found).forEach {
            fill.color = it
            canvas.drawRect(sizes.box(area), fill)
        }
    }

    private fun write(
        canvas: Canvas,
        area: Area,
        cell: GridCell,
    ) {
        if (cell.text.isEmpty()) return
        val box = sizes.box(area)
        val room = box.width() - GridSizes.INSIDE * 2
        if (room <= 0 || box.height() <= 0) return
        val key = area.top * COLUMNS + area.left
        val words = laid[key] ?: lay(cell, room).also { laid.put(key, it) }
        val side = cell.look.side ?: if (cell.isNumber) Side.END else Side.START
        val isOver = words.width > room
        // A number with its end cut off would be another number
        val scale = if (isOver && cell.isNumber) room / words.width else 1f
        val onLeft = side != Side.END != isRtl
        val x =
            when {
                side == Side.CENTER -> box.centerX() - words.width * scale / 2
                onLeft -> box.left + GridSizes.INSIDE
                else -> box.right - GridSizes.INSIDE - words.width * scale
            }
        val y = maxOf(box.top, box.centerY() - words.height * scale / 2)
        val clip = if (isOver && !cell.isNumber && !cell.look.wraps) wider(area, side, words.width, box) else box
        canvas.withClip(clip) {
            canvas.translate(x, y)
            canvas.scale(scale / Letters.FINE, scale / Letters.FINE)
            words.layout.draw(canvas)
        }
    }

    /** Long words go on over the empty cells beside them. */
    private fun wider(
        area: Area,
        side: Side,
        needed: Float,
        box: RectF,
    ): RectF {
        val isFree = { column: Int ->
            grid.at(area.top, column)?.text.isNullOrEmpty() && sizes.shape.merged.none { it.has(area.top, column) }
        }
        val more = needed - box.width() + GridSizes.INSIDE * 2
        val after = (area.right + 1 until sizes.columns).takeWhile(isFree)
        val before = (area.left - 1 downTo 0).takeWhile(isFree)
        val last =
            if (side ==
                Side.END
            ) {
                area.right
            } else {
                after.firstOrNull { sizes.start(it + 1) - sizes.start(area.right + 1) >= more }
                    ?: after.lastOrNull()
                    ?: area.right
            }
        val first =
            if (side == Side.START ||
                side == Side.BOTH
            ) {
                area.left
            } else {
                before.firstOrNull { sizes.start(area.left) - sizes.start(it) >= more }
                    ?: before.lastOrNull()
                    ?: area.left
            }
        return sizes.box(Area(area.top, first, area.bottom, last))
    }

    private fun lay(
        cell: GridCell,
        room: Float,
    ): Laid {
        val look = cell.look
        val color = look.color?.let(ink::of) ?: ink.letters
        val paint = Letters.paint(look.size, color, Letters.styleOf(look.isBold, look.isItalic))
        paint.isUnderlineText = look.isUnderlined
        val text = cell.text.take(LONGEST)
        val wide = if (look.wraps) room else Letters.width(text, paint) + 1
        // Its place comes from the sheet, and not from its words
        val isText =
            android.text.TextDirectionHeuristics.FIRSTSTRONG_LTR
                .isRtl(text, 0, text.length)
        val wanted = look.side ?: if (cell.isNumber) Side.END else Side.START
        val isTurned = isText != isRtl
        val side =
            when {
                !isTurned || wanted == Side.CENTER -> wanted
                wanted == Side.END -> Side.START
                else -> Side.END
            }
        val layout = Letters.layout(text, paint, wide, side)
        return Laid(layout, wide, layout.height / Letters.FINE)
    }

    private fun Area.meets(other: Area) =
        left <= other.right && right >= other.left && top <= other.bottom && bottom >= other.top

    private companion object {
        const val KEPT = 3_000
        const val FAR = 40
        const val LONGEST = 2_000
        const val COLUMNS = 16_384L
    }
}
