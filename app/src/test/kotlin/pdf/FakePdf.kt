package com.cleanfolder.app.pdf

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import java.io.IOException

/** Robolectric has no PDF, so this one has the words of [texts], one text on each page. A page "bad" is broken. */
class FakePdf(
    private val texts: List<String>,
    private val size: Size = Size(595f, 842f),
) : Pdf {
    var isClosed = false // why: a test asks for it
        private set
    var drawn = 0 // why: the same
        private set
    override val pages = texts.size
    override val hasWords = true

    override fun size(page: Int) = size

    override fun draw(
        page: Int,
        into: Bitmap,
        scale: Float,
        from: Offset,
    ) {
        check(!isClosed)
        if (texts[page] == "bad") throw IOException()
        drawn++
        val canvas = Canvas(into)
        canvas.translate(-from.x, -from.y)
        canvas.scale(scale, scale)
        val ink = Paint(Paint.ANTI_ALIAS_FLAG)
        texts[page].split(' ').forEachIndexed { at, word ->
            ink.textSize = if (at < 2) TITLE else LETTERS
            canvas.drawText(word, areaOf(at).left, areaOf(at).bottom, ink)
        }
        ink.color = BLUE
        listOf(90, 140, 120, 190, 230, 160).forEachIndexed { at, high ->
            canvas.drawRect(60f + at * 80, 760f - high, 120f + at * 80, 760f, ink)
        }
    }

    /** The first line has two big words. */
    private fun areaOf(word: Int): Rect {
        if (word < 2) return Rect(Offset(60f + word * 150, 70f), Size(140f, 26f))
        val at = word - 2
        return Rect(Offset(60f + at % 5 * 96, 130f + at / 5 * 26), Size(90f, 15f))
    }

    override fun find(
        page: Int,
        word: String,
    ) = texts[page]
        .split(' ')
        .mapIndexedNotNull { at, one -> areaOf(at).takeIf { one.contains(word, ignoreCase = true) } }
        .map(::listOf)

    override fun links(page: Int) =
        listOf(
            PdfLink(listOf(areaOf(2)), "https://example.org"),
            PdfLink(listOf(areaOf(3)), page = pages - 1, top = 100f),
        )

    override fun choose(
        page: Int,
        from: Edge,
        to: Edge,
    ): Chosen? {
        val words = texts[page].split(' ')
        val at = { edge: Edge ->
            if (edge.number !=
                Edge.NONE
            ) {
                edge.number
            } else {
                words.indices.indexOfFirst { edge.at in areaOf(it).inflate(4f) }
            }
        }
        val (first, last) = listOf(at(from), at(to)).sorted()
        if (first < 0) return null
        val areas = (first..last).map(::areaOf)
        val begin = Edge(areas.first().bottomLeft, first)
        return Chosen(
            page,
            words.slice(first..last).joinToString(" "),
            areas,
            begin,
            Edge(areas.last().bottomRight, last),
        )
    }

    override fun close() {
        isClosed = true
    }

    private companion object {
        const val TITLE = 28f
        const val LETTERS = 15f
        const val BLUE = 0xFF5B74E3.toInt()
    }
}
