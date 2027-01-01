package com.cleanfolder.app.office

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF

/** Draws a chart from its numbers, in its own simple way. */
internal class ChartPaint(
    private val chart: Chart,
    private val wide: Float,
    private val high: Float,
) {
    private val size = (minOf(wide, high) / 22).coerceIn(5f, 14f)
    private val ink = Paint(Paint.ANTI_ALIAS_FLAG)
    private val isPie = chart.kind == Chart.Kind.PIE || chart.kind == Chart.Kind.RING

    fun draw(canvas: Canvas) {
        val title = if (chart.title.isEmpty()) 0f else size * 2.4f
        if (title > 0) word(canvas, chart.title, wide / 2, size * 0.4f, wide, size * 1.4f)
        val names =
            if (isPie) {
                chart.names.zip(chart.rows.first().colors)
            } else {
                chart.rows.map { it.name to it.color }.filter { it.first.isNotBlank() && chart.rows.size > 1 }
            }
        val foot = if (names.isEmpty()) 0f else size * 2
        legend(canvas, names)
        val area = RectF(size, title + size / 2, wide - size, high - foot - size / 2)
        if (area.width() <= 0 || area.height() <= 0) return
        if (isPie) return pie(canvas, area)
        ChartAxes(
            chart,
            size,
        ) { on, text, x, top, most, side -> word(on, text, x, top, most, side = side) }.draw(canvas, area)
    }

    private fun legend(
        canvas: Canvas,
        names: List<Pair<String, Int>>,
    ) {
        val room = (wide - size * 2) / names.size.coerceAtLeast(1)
        names.take(MOST_NAMES).forEachIndexed { at, (name, color) ->
            val left = size + at * room
            ink.color = color
            canvas.drawRect(left, high - size * 1.5f, left + size * 0.8f, high - size * 0.7f, ink)
            val (from, most) = left + size * 1.2f to room - size * 1.6f
            if (most > size) word(canvas, name, from, high - size * 1.7f, most, size, Side.START)
        }
    }

    /** [side] says if [x] is its middle, its beginning or its end. */
    private fun word(
        canvas: Canvas,
        text: String,
        x: Float,
        top: Float,
        most: Float,
        size: Float = this.size,
        side: Side = Side.CENTER,
    ) {
        val paint = Letters.paint(size, GRAY)
        val layout =
            Letters.layout(
                text,
                paint,
                minOf(most, Letters.width(text, paint) + 1).coerceAtLeast(1f),
                mostLines = 1,
            )
        val width = layout.width / Letters.FINE
        val left =
            x -
                if (side == Side.CENTER) {
                    width / 2
                } else if (side == Side.END) {
                    width
                } else {
                    0f
                }
        canvas.withPlace(left, top) { layout.draw(canvas) }
    }

    private fun pie(
        canvas: Canvas,
        area: RectF,
    ) {
        val row = chart.rows.first()
        val values = row.values.map { (it ?: 0f).coerceAtLeast(0f) }
        val sum = values.sum().takeIf { it > 0 } ?: return
        val half = minOf(area.width(), area.height()) / 2
        val circle = RectF(area.centerX() - half, area.centerY() - half, area.centerX() + half, area.centerY() + half)
        val begins = values.runningFold(TOP) { from, value -> from + value / sum * 360 }
        values.forEachIndexed { at, value ->
            ink.color = row.colors.getOrElse(at) { row.color }
            canvas.drawArc(circle, begins[at], value / sum * 360, true, ink)
        }
        if (chart.kind == Chart.Kind.RING) {
            ink.color = Tones.WHITE
            canvas.drawCircle(area.centerX(), area.centerY(), half / 2, ink)
        }
    }

    private companion object {
        const val GRAY = 0xFF505050.toInt()
        const val TOP = -90f
        const val MOST_NAMES = 12
    }
}
