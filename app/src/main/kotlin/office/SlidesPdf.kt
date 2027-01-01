package com.cleanfolder.app.office

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.RectF
import android.icu.text.BreakIterator
import android.util.LruCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import com.cleanfolder.app.pdf.Chosen
import com.cleanfolder.app.pdf.Edge
import com.cleanfolder.app.pdf.Pdf
import com.cleanfolder.app.pdf.PdfLink
import com.cleanfolder.app.write.findAll

/** Slides in the place of the pages of a PDF, so everything that a person knows from there works here too. */
class SlidesPdf(
    private val file: OpenOffice,
    val show: Show,
) : Pdf {
    private val laid = LruCache<Int, SlidePaint>(KEPT)
    private val pictures = OfficePictures(file.shots)
    override val pages = show.count
    override val hasWords = true

    /** The printer can ask while a person still reads. */
    @Synchronized
    private fun slide(page: Int): SlidePaint =
        laid[page] ?: SlidePaint(show.slide(page), show.width, show.height, pictures::get).also { laid.put(page, it) }

    override fun size(page: Int) = Size(show.width, show.height)

    override fun draw(
        page: Int,
        into: Bitmap,
        scale: Float,
        from: Offset,
    ) {
        val canvas = Canvas(into)
        canvas.translate(-from.x, -from.y)
        canvas.scale(scale, scale)
        slide(page).draw(canvas)
    }

    /** For the printer, in points. */
    fun draw(
        page: Int,
        canvas: Canvas,
    ) = slide(page).draw(canvas)

    override fun find(
        page: Int,
        word: String,
    ): List<List<Rect>> = slide(page).let { on -> findAll(on.text, word).map { on.areas(it, it + word.length) } }

    override fun links(page: Int): List<PdfLink> =
        slide(page).lines.flatMap { line ->
            val text = line.text as? android.text.Spanned ?: return@flatMap emptyList()
            text.getSpans(0, text.length, LinkSpan::class.java).map { span ->
                PdfLink(line.areas(text.getSpanStart(span), text.getSpanEnd(span)).map { it.rect() }, span.address)
            }
        }

    private fun SlidePaint.areas(
        from: Int,
        to: Int,
    ): List<Rect> =
        lines
            .filter { it.start < to && it.end > from }
            .flatMap { line -> line.areas(from - line.start, to - line.start).map { it.rect() } }

    private fun RectF.rect() = Rect(left, top, right, bottom)

    override fun choose(
        page: Int,
        from: Edge,
        to: Edge,
    ): Chosen? {
        val on = slide(page)
        val (first, second) = (on.letterAt(from) ?: return null) to (on.letterAt(to) ?: return null)
        val (start, end) =
            if (from === to ||
                first == second
            ) {
                wordAround(on.text, first) ?: return null
            } else {
                minOf(first, second) to
                    maxOf(first, second)
            }
        val areas = on.areas(start, end)
        val text = on.text.substring(start, end)
        if (text.isBlank() || areas.isEmpty()) return null
        return Chosen(page, text, areas, Edge(areas.first().bottomLeft, start), Edge(areas.last().bottomRight, end))
    }

    private fun SlidePaint.letterAt(edge: Edge): Int? {
        if (edge.number != Edge.NONE) return edge.number.coerceIn(0, text.length)
        val (far, letter) =
            lines
                .filter { it.text.isNotBlank() }
                .map { line -> line.nearest(edge.at.x, edge.at.y).let { it.first to line.start + it.second } }
                .minByOrNull { it.first } ?: return null
        return letter.takeIf { far < NEAR }
    }

    private fun wordAround(
        text: String,
        at: Int,
    ): Pair<Int, Int>? {
        if (text.isBlank()) return null
        val words = BreakIterator.getWordInstance().also { it.setText(text) }
        val end = words.following(at.coerceIn(0, text.length - 1))
        return if (end == BreakIterator.DONE) null else words.previous() to end
    }

    override fun close() {
        laid.evictAll()
        file.close()
    }

    private companion object {
        const val KEPT = 8

        /** A finger so many points beside the words still means them. */
        const val NEAR = 24f
    }
}
