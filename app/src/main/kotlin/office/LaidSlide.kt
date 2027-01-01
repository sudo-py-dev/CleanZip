package com.cleanfolder.app.office

import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Path
import android.graphics.RectF
import android.text.StaticLayout
import androidx.core.graphics.withTranslation
import kotlin.math.abs

/** One line of words with its place. It knows where each of its letters stands. */
internal class LaidLine(
    val layout: StaticLayout,
    val left: Float,
    val top: Float,
    val mark: StaticLayout?,
    val markLeft: Float,
    /** From its thing to the slide. */
    private val form: Matrix,
    /** Where its first letter stands in all words of the slide. */
    val start: Int,
) {
    val text get() = layout.text
    val end get() = start + text.length

    fun draw(canvas: Canvas) {
        canvas.withPlace(left, top) { layout.draw(canvas) }
        if (mark != null) canvas.withPlace(markLeft, top) { mark.draw(canvas) }
    }

    /** One area for each row, on the slide. */
    fun areas(
        from: Int,
        to: Int,
    ): List<RectF> {
        val (first, last) = from.coerceIn(0, text.length) to to.coerceIn(0, text.length)
        return (layout.getLineForOffset(first)..layout.getLineForOffset(last)).mapNotNull { row ->
            val (begin, end) = maxOf(first, layout.getLineStart(row)) to minOf(last, layout.getLineEnd(row))
            if (begin >= end) return@mapNotNull null
            val path = Path().also { layout.getSelectionPath(begin, end, it) }
            val area = RectF().also { path.computeBounds(it, true) }
            if (area.isEmpty) return@mapNotNull null
            // A chosen row goes to the edge of the box, and its words do not
            area.left = maxOf(area.left, layout.getLineLeft(row))
            area.right = minOf(area.right, layout.getLineRight(row))
            area.top = layout.getLineTop(row).toFloat()
            area.bottom = layout.getLineBottom(row).toFloat()
            RectF(
                left + area.left / Letters.FINE,
                top + area.top / Letters.FINE,
                left + area.right / Letters.FINE,
                top + area.bottom / Letters.FINE,
            ).also(form::mapRect)
        }
    }

    /** How far it is, and the letter there. */
    fun nearest(
        x: Float,
        y: Float,
    ): Pair<Float, Int> {
        val point = floatArrayOf(x, y)
        Matrix().also { form.invert(it) }.mapPoints(point)
        val (across, down) = (point[0] - left) * Letters.FINE to (point[1] - top) * Letters.FINE
        val row = layout.getLineForVertical(down.toInt().coerceIn(0, layout.height))
        val far =
            maxOf(0f, -down, down - layout.height) +
                maxOf(0f, layout.getLineLeft(row) - across, across - layout.getLineRight(row))
        return abs(far) / Letters.FINE to layout.getOffsetForHorizontal(row, across)
    }
}

internal inline fun Canvas.withPlace(
    left: Float,
    top: Float,
    draw: () -> Unit,
) = withTranslation(left, top) {
    scale(1 / Letters.FINE, 1 / Letters.FINE)
    draw()
}

/** Puts the words of a box into it. */
internal object WordsInBox {
    fun lay(
        writing: Writing,
        wide: Float,
        high: Float,
        form: Matrix,
        start: Int,
        left: Float = 0f,
        top: Float = 0f,
    ): List<LaidLine> {
        val space = writing.space
        val room = (wide - space.left - space.right).coerceAtLeast(1f)
        val laid =
            writing.lines.map { line ->
                line to
                    layout(line, if (writing.wraps) room else maxOf(room, widthOf(line)))
            }
        val whole = laid.sumOf { (line, it) -> (line.before + it.height / Letters.FINE).toDouble() }.toFloat()
        val free = high - space.top - space.bottom - whole
        val below =
            when (writing.stands) {
                Side.CENTER -> free / 2
                Side.END -> free
                else -> 0f
            }
        var y = top + space.top + below // why: line after line
        var letter = start // why: the same
        return laid.map { (line, layout) ->
            y += line.before
            val isRtl = layout.getParagraphDirection(0) == RTL
            val mark = line.mark?.let { markOf(it, line, room) }
            val away = (room - layout.width / Letters.FINE) / 2
            val x = left + space.left + if (writing.wraps) (if (isRtl) 0f else line.start) else away
            val beside = (line.start + line.first).coerceAtLeast(0f)
            val markLeft =
                if (isRtl) {
                    left + space.left + room - beside - (mark?.width ?: 0) / Letters.FINE
                } else {
                    left + space.left +
                        beside
                }
            LaidLine(layout, x, y, mark, markLeft, form, letter).also {
                y += layout.height / Letters.FINE
                letter = it.end + 1
            }
        }
    }

    /** So high a cell has to be. */
    fun height(
        writing: Writing,
        wide: Float,
    ): Float {
        val room = (wide - writing.space.left - writing.space.right).coerceAtLeast(1f)
        val lines = writing.lines.sumOf { (it.before + layout(it, room).height / Letters.FINE).toDouble() }
        return lines.toFloat() + writing.space.top + writing.space.bottom
    }

    private fun widthOf(line: SlideLine) = Letters.width(Letters.spanned(line.bits), paintOf(line)) + line.start + 1

    private fun paintOf(line: SlideLine) =
        Letters.paint(
            line.bits
                .firstOrNull()
                ?.ink
                ?.size ?: USUAL,
        )

    private fun layout(
        line: SlideLine,
        room: Float,
    ) = Letters.layout(
        Letters.spanned(line.bits),
        paintOf(line),
        (room - line.start).coerceAtLeast(1f),
        line.side,
        line.isRtl,
        line.high,
    )

    private fun markOf(
        mark: String,
        line: SlideLine,
        room: Float,
    ): StaticLayout {
        val ink = line.bits.first().ink
        val paint = Letters.paint(ink.size, ink.color ?: Tones.BLACK, Letters.styleOf(ink.isBold, ink.isItalic))
        return Letters.layout(mark, paint, minOf(room, Letters.width(mark, paint) + 1), high = line.high)
    }

    private const val USUAL = 18f
    private const val RTL = -1
}
