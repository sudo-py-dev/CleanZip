package com.cleanfolder.app.pdf

import android.graphics.Bitmap
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size

/** Where a choice of words begins or ends. A finger only has a place, words have a number too. */
class Edge(
    val at: Offset,
    val number: Int = NONE,
) {
    companion object {
        const val NONE = -1
    }
}

/** Words that a person chose on one page. */
class Chosen(
    val page: Int,
    val text: String,
    val areas: List<Rect>,
    val from: Edge,
    val to: Edge,
)

/** An area that leads to a web [address], or to the height [top] of a [page]. */
class PdfLink(
    val areas: List<Rect>,
    val address: String? = null,
    val page: Int = 0,
    val top: Float = 0f,
)

/** An open PDF. All places are in the points of its page, from the top left. Only one thread may ask it at a time. */
interface Pdf : AutoCloseable {
    val pages: Int

    /** This Android can find and choose words, and knows links. */
    val hasWords: Boolean

    fun size(page: Int): Size

    /** What of the page fits into the picture, when it is this [scale] and begins at [from]. */
    fun draw(
        page: Int,
        into: Bitmap,
        scale: Float,
        from: Offset,
    )

    /** For each place its areas, because it can go over two lines. */
    fun find(
        page: Int,
        word: String,
    ): List<List<Rect>>

    fun links(page: Int): List<PdfLink>

    /** With twice the same edge it is the word there. Null: there is none. */
    fun choose(
        page: Int,
        from: Edge,
        to: Edge,
    ): Chosen?
}

/** It is closed for everybody without the password. */
class PdfLocked : Exception()
