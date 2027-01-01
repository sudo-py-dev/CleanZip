package com.cleanfolder.app.write

import android.text.Spanned
import android.text.style.BackgroundColorSpan
import android.text.style.ForegroundColorSpan
import androidx.compose.ui.graphics.toArgb
import com.cleanfolder.app.ui.theme.InkColors

/** Where a word was found, and which one is shown now. */
data class Found(
    val places: List<Int> = emptyList(),
    val length: Int = 0,
    val now: Int = 0,
) {
    val span get() = places.getOrNull(now)?.let { Span(it, it + length) }
}

/** Colors only what can be seen and a little around it, so that a long text is as light as a short one. */
internal class PenPaint(
    private val pen: Pen,
) {
    private class Letters(
        color: Int,
    ) : ForegroundColorSpan(color)

    private class Behind(
        color: Int,
    ) : BackgroundColorSpan(color)

    /** Null: something was written since, and the next ones are on their way. */
    private var tints: List<Tinted>? = null
    private var painted = IntRange.EMPTY // why: a small move of the page needs no new colors

    var look: PenLook? = null // why: light and dark have other colors
        set(value) {
            field = value
            again()
        }

    var found = Found() // why: the search goes on while the page stays
        set(value) {
            if (field == value) return
            field = value
            again()
        }

    fun show(tints: List<Tinted>) {
        this.tints = tints
        again()
    }

    /** The places are no longer right. What is painted moves with its letters. */
    fun isOld() {
        tints = null
        painted = IntRange.EMPTY
    }

    private fun again() {
        painted = IntRange.EMPTY
        see()
    }

    /** The page has moved. */
    fun see() {
        val tints = tints ?: return
        val look = look ?: return
        val seen = pen.seenSigns() ?: return
        if (seen.first >= painted.first && seen.last <= painted.last) return
        val text = pen.text
        val more = seen.last - seen.first + 1
        val room = (seen.first - more).coerceAtLeast(0)..(seen.last + more).coerceAtMost(text.length)
        text.getSpans(0, text.length, Letters::class.java).forEach(text::removeSpan)
        text.getSpans(0, text.length, Behind::class.java).forEach(text::removeSpan)
        val first = tints.binarySearch { if (it.to <= room.first) -1 else 1 }.let { -it - 1 }
        tints.subList(first, tints.size).asSequence().takeWhile { it.from < room.last }.forEach {
            paint(Letters(look.ink.of(it.ink)), Span(it.from, it.to))
        }
        val length = found.length
        found.places.forEachIndexed { index, at ->
            if (at + length < room.first || at > room.last) return@forEachIndexed
            val color = if (index == found.now) look.ink.foundNow else look.ink.found
            paint(Behind(color.toArgb()), Span(at, at + length))
        }
        painted = room
    }

    private fun paint(
        what: Any,
        span: Span,
    ) {
        val text = pen.text
        if (span.to <= text.length) text.setSpan(what, span.from, span.to, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
    }

    private fun InkColors.of(ink: Ink) =
        when (ink) {
            Ink.WORD -> word
            Ink.STRING -> string
            Ink.NUMBER -> number
            Ink.REMARK -> remark
        }.toArgb()
}
