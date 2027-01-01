package com.cleanfolder.app.office

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.text.TextDirectionHeuristics
import androidx.core.graphics.withClip
import androidx.core.graphics.withTranslation

/** A text on paper. Its pages end where the paper ends. */
internal class StoryPress(
    private val story: Story,
    private val pictures: OfficePictures,
) : Press {
    /** What stays together: one line of words, one line of a table, or one picture. */
    private class Slice(
        val height: Float,
        /** A heading is never the last on a page. */
        val more: Float = 0f,
        val draw: (Canvas) -> Unit = {},
    )

    private val ink = PaperInk(false)
    private val edge =
        Paint().apply {
            style = Paint.Style.STROKE
            color = ink.quiet
            strokeWidth = THIN
        }
    private val fill = Paint()
    private var pages = emptyList<List<Slice>>() // why: another paper needs other pages
    private var room = 0f // why: the same

    override fun lay(
        width: Float,
        height: Float,
    ): Int {
        room = height - MARGIN * 2
        val all = ArrayList<List<Slice>>()
        var page = ArrayList<Slice>() // why: it is full at some time, and then comes the next one
        var used = 0f // why: the same
        story.lines.forEachIndexed { at, part ->
            val isTable = part is Part.Table && story.lines.getOrNull(at + 1) is Part.Table
            (slices(part, width - MARGIN * 2) + Slice(if (isTable) 0f else GAP)).forEach { slice ->
                if (used + slice.height + slice.more > room && page.isNotEmpty()) {
                    all += page
                    page = ArrayList()
                    used = 0f
                }
                page += slice
                used += slice.height
            }
        }
        if (page.isNotEmpty()) all += page
        pages = all.ifEmpty { listOf(emptyList()) }
        return pages.size
    }

    override fun draw(
        page: Int,
        canvas: Canvas,
    ) {
        canvas.translate(MARGIN, MARGIN)
        pages[page].forEach { slice ->
            // Only a line of a table can be higher than the paper
            val scale = (room / slice.height.coerceAtLeast(1f)).coerceAtMost(1f)
            canvas.withTranslation {
                scale(scale, scale)
                slice.draw(this)
            }
            canvas.translate(0f, slice.height)
        }
    }

    private fun slices(
        part: Part,
        width: Float,
    ): List<Slice> =
        when (part) {
            is Part.Line -> line(part, width)
            is Part.Table -> part.rows.map { row(it, part, width) }
            is Part.Shot -> listOfNotNull(shot(part, width))
        }

    private fun line(
        line: Part.Line,
        width: Float,
    ): List<Slice> {
        val text = line.text
        val isRtl = line.isRtl ?: TextDirectionHeuristics.FIRSTSTRONG_LTR.isRtl(text, 0, text.length)
        val isPlain = line.level > 0 && line.bits.all { it.ink.size == 1f && !it.ink.isBold }
        val size = if (isPlain) LETTERS_ON_PAPER * SIZES.getOrElse(line.level - 1) { 1f } else LETTERS_ON_PAPER
        val bits = if (isPlain) line.bits.map { it.copy(ink = it.ink.copy(isBold = true)) } else line.bits
        val mark = line.mark?.let { Letters.layout(it, Letters.paint(size), MARK) }
        val before = if (mark == null) 0f else MARK * line.depth.coerceIn(0, DEEPEST) + MARK
        val words = Letters.spanned(bits, size, ink.link)
        val layout = Letters.layout(words, Letters.paint(size), width - before, line.side, isRtl, LOOSE)
        return (0 until layout.lineCount).map { at ->
            val (top, bottom) = layout.getLineTop(at) to layout.getLineBottom(at)
            Slice((bottom - top) / Letters.FINE, if (line.level > 0) KEPT else 0f) { canvas ->
                canvas.withPlace(if (isRtl) 0f else before, -top / Letters.FINE) {
                    canvas.withClip(0, top, layout.width, bottom) { layout.draw(canvas) }
                }
                if (at > 0 || mark == null) return@Slice
                val x = if (isRtl) width - before + (before - mark.getLineWidth(0) / Letters.FINE) else before - MARK
                canvas.withPlace(x, 0f) { mark.draw(canvas) }
            }
        }
    }

    private fun row(
        cells: List<Cell>,
        table: Part.Table,
        width: Float,
    ): Slice {
        val all = table.widths.sum().coerceAtLeast(1f)
        val ends = table.widths.runningFold(0f) { at, wide -> at + wide / all * width }
        val starts = cells.runningFold(0) { at, cell -> at + cell.span }
        val boxes =
            cells.mapIndexed { at, cell ->
                val (from, to) = ends.at(starts[at]) to ends.at(starts[at + 1])
                val inside = cell.parts.flatMap { slices(it, (to - from - IN * 2).coerceAtLeast(1f)) }
                Triple(if (table.isRtl) width - to else from, to - from, cell to inside)
            }
        val high = boxes.maxOfOrNull { (_, _, cell) -> cell.second.sumOf { it.height.toDouble() } }?.toFloat() ?: 0f
        return Slice(high + IN * 2) { canvas ->
            boxes.forEach { (left, wide, filled) ->
                val (cell, inside) = filled
                val box = RectF(left, 0f, left + wide, high + IN * 2)
                if (cell.back != null) canvas.drawRect(box, fill.apply { color = cell.back })
                canvas.drawRect(box, edge)
                canvas.withTranslation(left + IN, IN) {
                    inside.forEach {
                        withTranslation { it.draw(this) }
                        translate(0f, it.height)
                    }
                }
            }
        }
    }

    private fun List<Float>.at(index: Int) = this[index.coerceIn(indices)]

    private fun shot(
        shot: Part.Shot,
        width: Float,
    ): Slice? {
        val picture = pictures.get(shot.way) ?: return null
        val wide = shot.width?.takeIf { it > 0 } ?: picture.width.toFloat()
        val high = shot.height?.takeIf { it > 0 } ?: (wide * picture.height / picture.width)
        val scale = minOf(1f, width / wide, room / high)
        val box = RectF(0f, 0f, wide * scale, high * scale).apply { offset((width - wide * scale) / 2, 0f) }
        // why: it is asked for again when it is drawn, so not all pictures of a file are in the memory
        return Slice(high * scale) { canvas ->
            pictures.get(shot.way)?.let { canvas.drawBitmap(it, null, box, Paint(Paint.FILTER_BITMAP_FLAG)) }
        }
    }

    private companion object {
        const val MARGIN = 54f
        const val LETTERS_ON_PAPER = 11f
        const val GAP = 6f
        const val KEPT = 40f
        const val LOOSE = 1.1f
        const val MARK = 18f
        const val DEEPEST = 8
        const val IN = 4f
        const val THIN = 0.5f
    }
}
