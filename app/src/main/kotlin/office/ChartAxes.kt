package com.cleanfolder.app.office

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.text.Layout
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.pow

/** Writes a word at a place, with so much room for it. */
internal fun interface ChartWord {
    fun write(
        canvas: Canvas,
        text: String,
        x: Float,
        top: Float,
        most: Float,
        side: Side,
    )
}

/** All charts with numbers on a line. */
internal class ChartAxes(
    private val chart: Chart,
    private val size: Float,
    private val words: ChartWord,
) {
    private val ink = Paint(Paint.ANTI_ALIAS_FLAG)

    fun draw(
        canvas: Canvas,
        area: RectF,
    ) {
        val sums =
            if (chart.isStacked) {
                chart.names.indices.map { at ->
                    chart.rows.sumOf { (it.values.getOrNull(at) ?: 0f).toDouble() }.toFloat()
                }
            } else {
                chart.rows.flatMap { it.values.filterNotNull() }
            }
        val (least, most) = minOf(0f, sums.minOrNull() ?: 0f) to maxOf(0f, sums.maxOrNull() ?: 0f)
        val step = stepFor(most - least)
        val (bottom, top) = floor(least / step) * step to ceil(most / step) * step
        val isLying = chart.kind == Chart.Kind.BARS
        val marks = generateSequence(bottom) { it + step }.takeWhile { it <= top + step / 2 }.toList()
        val space = marks.maxOf { Layout.getDesiredWidth(say(it), Letters.paint(size)) } / Letters.FINE + size / 2
        val names = if (isLying) minOf(area.width() / 3, size * 8) else space
        val plot = RectF(area.left + names, area.top, area.right, area.bottom - size * 1.5f)
        val share = { value: Float -> (value - bottom) / (top - bottom).coerceAtLeast(step) }
        marks.forEach { mark ->
            ink.color = LINE
            ink.strokeWidth = THIN
            if (isLying) {
                val x = plot.left + share(mark) * plot.width()
                canvas.drawLine(x, plot.top, x, plot.bottom, ink)
                words.write(canvas, say(mark), x, plot.bottom + size * 0.3f, plot.width(), Side.CENTER)
            } else {
                val y = plot.bottom - share(mark) * plot.height()
                canvas.drawLine(plot.left, y, plot.right, y, ink)
                words.write(canvas, say(mark), plot.left - size * 0.4f, y - size * 0.6f, space, Side.END)
            }
        }
        names(canvas, plot, isLying, names)
        if (isLying ||
            chart.kind == Chart.Kind.COLUMNS
        ) {
            bars(canvas, plot, isLying, share)
        } else {
            lines(canvas, plot, share)
        }
    }

    private fun names(
        canvas: Canvas,
        plot: RectF,
        isLying: Boolean,
        room: Float,
    ) {
        val count = chart.names.size
        val each = (if (isLying) plot.height() else plot.width()) / count
        // With many there is no room for each name
        val step = ceil((if (isLying) size * 1.2f else size * 3) / each).toInt().coerceAtLeast(1)
        for (at in 0 until count step step) {
            val (name, middle) = chart.names[at] to (at + 0.5f) * each
            if (isLying) {
                words.write(canvas, name, plot.left - size * 0.4f, plot.bottom - middle - size * 0.6f, room, Side.END)
            } else {
                words.write(canvas, name, plot.left + middle, plot.bottom + size * 0.3f, each * step - 1, Side.CENTER)
            }
        }
    }

    private fun bars(
        canvas: Canvas,
        plot: RectF,
        isLying: Boolean,
        share: (Float) -> Float,
    ) {
        val each = (if (isLying) plot.height() else plot.width()) / chart.names.size
        val beside = if (chart.isStacked) 1 else chart.rows.size
        val thick = each * FILLED / beside
        chart.names.indices.forEach { at ->
            val values = chart.rows.map { it.values.getOrNull(at) ?: 0f }
            val sums = values.runningFold(0f, Float::plus)
            chart.rows.forEachIndexed { row, set ->
                val (below, value) = sums[row] to values[row]
                val from = share(if (chart.isStacked) below else 0f)
                val to = share(if (chart.isStacked) below + value else value)
                val side = at * each + each * (1 - FILLED) / 2 + if (chart.isStacked) 0f else row * thick
                ink.color = set.color
                if (isLying) {
                    val (left, right) =
                        plot.left + minOf(from, to) * plot.width() to
                            plot.left + maxOf(from, to) * plot.width()
                    canvas.drawRect(left, plot.bottom - side - thick, right, plot.bottom - side, ink)
                } else {
                    val (top, bottom) =
                        plot.bottom - maxOf(from, to) * plot.height() to
                            plot.bottom - minOf(from, to) * plot.height()
                    canvas.drawRect(plot.left + side, top, plot.left + side + thick, bottom, ink)
                }
            }
        }
    }

    private fun lines(
        canvas: Canvas,
        plot: RectF,
        share: (Float) -> Float,
    ) = chart.rows.forEach { row ->
        val each = plot.width() / chart.names.size
        val points =
            row.values.mapIndexedNotNull { at, value ->
                value?.let { plot.left + (at + 0.5f) * each to plot.bottom - share(it) * plot.height() }
            }
        if (points.isEmpty()) return@forEach
        val path = Path()
        points.forEachIndexed { at, (x, y) -> if (at == 0) path.moveTo(x, y) else path.lineTo(x, y) }
        ink.color = row.color
        if (chart.kind == Chart.Kind.AREAS) {
            val ground = plot.bottom - share(0f) * plot.height()
            path.lineTo(points.last().first, ground)
            path.lineTo(points.first().first, ground)
            path.close()
        } else {
            ink.style = Paint.Style.STROKE
            ink.strokeWidth = THICK
        }
        canvas.drawPath(path, ink)
        ink.style = Paint.Style.FILL
    }

    companion object {
        private const val LINE = 0xFFD9D9D9.toInt()
        private const val THIN = 0.5f
        private const val THICK = 2f
        private const val FILLED = 0.66f

        private fun say(value: Float) = NumberLook("#,##0.##").format(value.toBigDecimal().toPlainString()).trimEnd('.')

        /** 1, 2 or 5, with zeros, so that about five of them fit. */
        fun stepFor(range: Float): Float {
            if (range <= 0 || !range.isFinite()) return 1f
            val rough = range / 5
            val base = 10f.pow(floor(log10(rough)))
            return base * (listOf(1f, 2f, 5f).firstOrNull { it * base >= rough } ?: 10f)
        }
    }
}
