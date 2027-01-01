package com.cleanfolder.app.office

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import androidx.core.graphics.withClip
import androidx.core.graphics.withMatrix

/** A slide with each thing in its place, ready to be drawn in points, and to be searched. */
internal class SlidePaint(
    private val slide: Slide,
    private val wide: Float,
    private val high: Float,
    picture: (String) -> Bitmap?,
) {
    private class Laid(
        val thing: Thing,
        val form: Matrix,
        val lines: List<LaidLine>,
        val cells: List<LaidCell>,
    )

    private class LaidCell(
        val area: RectF,
        val fill: Fill?,
    )

    private val fills = FillPaint(picture)
    private val all: List<Laid>

    init {
        var letter = 0 // why: thing after thing
        all =
            slide.things.map { thing ->
                val form = formOf(thing)
                val (lines, cells) = lay(thing, form, letter)
                lines.lastOrNull()?.let { letter = it.end + 1 }
                Laid(thing, form, lines, cells)
            }
    }

    val lines = all.flatMap { it.lines }

    /** All words, one line below the other. */
    val text = lines.joinToString("\n") { it.text }

    private fun formOf(thing: Thing) =
        Matrix().apply {
            setTranslate(thing.place.left, thing.place.top)
            preRotate(thing.look.turn, thing.place.width / 2, thing.place.height / 2)
        }

    private fun lay(
        thing: Thing,
        form: Matrix,
        start: Int,
    ): Pair<List<LaidLine>, List<LaidCell>> {
        val table = thing.table
        val (wide, high) = thing.place.width to thing.place.height
        if (table == null) {
            return thing.writing?.let { WordsInBox.lay(it, wide, high, form, start) }.orEmpty() to emptyList()
        }
        val lefts = table.widths.runningFold(0f, Float::plus)
        val right = { at: Int -> lefts.getOrElse(at) { lefts.last() } }
        val heights =
            table.rows.mapIndexed { row, cells ->
                val words =
                    cells.mapIndexedNotNull { at, cell ->
                        if (cell?.rows != 1) return@mapIndexedNotNull null
                        WordsInBox.height(cell.writing, right(at + cell.columns) - right(at))
                    }
                maxOf(table.heights.getOrElse(row) { 0f }, words.maxOrNull() ?: 0f)
            }
        val tops = heights.runningFold(0f, Float::plus)
        val lines = ArrayList<LaidLine>()
        val laid =
            table.rows.flatMapIndexed { row, cells ->
                cells.mapIndexedNotNull { at, cell ->
                    if (cell == null) return@mapIndexedNotNull null
                    val bottom = tops.getOrElse(row + cell.rows) { tops.last() }
                    val area = RectF(right(at), tops[row], right(at + cell.columns), bottom)
                    val letter = lines.lastOrNull()?.let { it.end + 1 } ?: start
                    lines +=
                        WordsInBox.lay(cell.writing, area.width(), area.height(), form, letter, area.left, area.top)
                    LaidCell(area, cell.fill)
                }
            }
        return lines to laid
    }

    fun draw(canvas: Canvas) =
        canvas.withClip(0f, 0f, wide, high) {
            canvas.drawColor(Tones.WHITE)
            slide.back?.let {
                fills.draw(
                    canvas,
                    Path().apply { addRect(0f, 0f, wide, high, Path.Direction.CW) },
                    it,
                    wide,
                    high,
                )
            }
            all.forEach { laid -> canvas.withMatrix(laid.form) { draw(canvas, laid) } }
        }

    private fun draw(
        canvas: Canvas,
        laid: Laid,
    ) {
        val (wide, high) = laid.thing.place.width to laid.thing.place.height
        val look = laid.thing.look
        val path = SlideForms.path(look, wide, high)
        if (look.isMirrored || look.isUpsideDown) {
            val flip = Matrix()
            flip.setScale(if (look.isMirrored) -1f else 1f, if (look.isUpsideDown) -1f else 1f, wide / 2, high / 2)
            path.transform(flip)
        }
        look.fill?.let { fills.draw(canvas, path, it, wide, high) }
        look.rim?.let { canvas.drawPath(path, rim(it)) }
        laid.cells.forEach { cell ->
            val area = Path().apply { addRect(cell.area, Path.Direction.CW) }
            cell.fill?.let { fills.draw(canvas, area, it, cell.area.width(), cell.area.height()) }
            canvas.drawPath(area, rim(CELL))
        }
        laid.thing.chart?.let { ChartPaint(it, wide, high).draw(canvas) }
        laid.lines.forEach { it.draw(canvas) }
    }

    private fun rim(rim: Rim) =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = rim.color
            strokeWidth = rim.width
        }

    private companion object {
        val CELL = Rim(Tones.WHITE, 1f)
    }
}
