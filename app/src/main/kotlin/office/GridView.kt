package com.cleanfolder.app.office

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import androidx.core.graphics.withClip

/** Draws what of a sheet is on the screen: what stays still, what moves, and the letters and numbers at the edges. */
internal class GridView(
    private val place: GridPlace,
    private val paint: GridPaint,
    private val ink: PaperInk,
) {
    private val sizes = place.sizes
    private val isRtl = sizes.shape.isRtl
    private val fill = Paint()
    private val line =
        Paint().apply {
            color = ink.line
            style = Paint.Style.STROKE
        }
    private val letters =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            textSize = LETTERS
        }

    /** A part of the screen with its own way. From and to are from the corner where the reading begins. */
    private class Band(
        val from: Float,
        val to: Float,
        /** So far what is in it has moved. */
        val away: Float,
        val first: Int,
        val last: Int,
    )

    fun draw(
        canvas: Canvas,
        chosen: Area?,
        found: (row: Int, column: Int) -> Int?,
    ) {
        val (wide, high) = place.wide to place.high
        val head = place.headWide
        val across =
            bands(head, wide, sizes.start(place.stillColumns), place.stillColumns, place.away.x, sizes::columnAt)
        val down = bands(GridPlace.HEAD, high, sizes.top(place.stillRows), place.stillRows, place.away.y, sizes::rowAt)
        canvas.scale(place.scale, place.scale)
        canvas.drawColor(ink.paper)
        down.forEach { rows ->
            across.forEach { columns ->
                canvas.withClip(clip(columns, rows, wide)) {
                    canvas.translate(shift(columns, wide), rows.from - rows.away)
                    paint.draw(canvas, Area(rows.first, columns.first, rows.last, columns.last), found)
                    if (chosen != null) frame(canvas, sizes.box(chosen))
                }
            }
        }
        heads(canvas, across, down, chosen)
        edges(canvas, across, down)
    }

    private fun bands(
        head: Float,
        end: Float,
        still: Float,
        count: Int,
        away: Float,
        at: (Float) -> Int,
    ): List<Band> {
        val moves = Band(head + still, end, away + still, at(still + away), at(away + end - head))
        return if (count == 0) listOf(moves) else listOf(Band(head, head + still, 0f, 0, count - 1), moves)
    }

    private fun clip(
        columns: Band,
        rows: Band,
        wide: Float,
    ) = if (isRtl) {
        RectF(
            wide - columns.to,
            rows.from,
            wide - columns.from,
            rows.to,
        )
    } else {
        RectF(columns.from, rows.from, columns.to, rows.to)
    }

    private fun shift(
        columns: Band,
        wide: Float,
    ) = if (isRtl) wide - columns.from + columns.away - sizes.width else columns.from - columns.away

    private fun frame(
        canvas: Canvas,
        box: RectF,
    ) {
        fill.color = ink.chosen
        canvas.drawRect(box, fill)
        val thick = Paint(line).apply { color = ink.link }
        thick.strokeWidth = THICK
        canvas.drawRect(box, thick)
    }

    private fun heads(
        canvas: Canvas,
        across: List<Band>,
        down: List<Band>,
        chosen: Area?,
    ) {
        val wide = place.wide
        across.forEach { band ->
            val top = Band(0f, GridPlace.HEAD, 0f, 0, 0)
            canvas.withClip(clip(band, top, wide)) {
                (band.first..band.last).forEach { column ->
                    val box = sizes.box(Area(0, column)).apply { offset(shift(band, wide), 0f) }
                    box.top = 0f
                    box.bottom = GridPlace.HEAD
                    head(canvas, box, Area.letters(column), chosen != null && column in chosen.left..chosen.right)
                }
            }
        }
        down.forEach { band ->
            val side = Band(0f, place.headWide, 0f, 0, 0)
            canvas.withClip(clip(side, band, wide)) {
                (band.first..band.last).forEach { row ->
                    val top = sizes.top(row) + band.from - band.away
                    val left = if (isRtl) wide - place.headWide else 0f
                    val box = RectF(left, top, left + place.headWide, top + sizes.top(row + 1) - sizes.top(row))
                    head(canvas, box, "${row + 1}", chosen != null && row in chosen.top..chosen.bottom)
                }
            }
        }
        val corner = if (isRtl) wide - place.headWide else 0f
        fill.color = ink.head
        canvas.drawRect(corner, 0f, corner + place.headWide, GridPlace.HEAD, fill)
    }

    private fun head(
        canvas: Canvas,
        box: RectF,
        name: String,
        isChosen: Boolean,
    ) {
        if (box.isEmpty) return
        fill.color = ink.head
        canvas.drawRect(box, fill)
        if (isChosen) canvas.drawRect(box, fill.apply { color = ink.chosen })
        canvas.drawRect(box, line)
        letters.color = if (isChosen) ink.link else ink.quiet
        letters.isFakeBoldText = isChosen
        canvas.drawText(name, box.centerX(), box.centerY() + LETTERS * LOW, letters)
    }

    /** Where what stays still ends. */
    private fun edges(
        canvas: Canvas,
        across: List<Band>,
        down: List<Band>,
    ) {
        val edge = Paint(line).apply { color = ink.quiet }
        if (across.size > 1) {
            val x = across.first().to.let { if (isRtl) place.wide - it else it }
            canvas.drawLine(x, 0f, x, place.high, edge)
        }
        if (down.size > 1) canvas.drawLine(0f, down.first().to, place.wide, down.first().to, edge)
    }

    private companion object {
        const val LETTERS = 12f
        const val LOW = 0.36f
        const val THICK = 2f
    }
}
