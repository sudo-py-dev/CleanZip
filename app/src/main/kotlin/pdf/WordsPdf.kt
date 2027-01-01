package com.cleanfolder.app.pdf

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.graphics.Point
import android.graphics.RectF
import android.graphics.pdf.LoadParams
import android.graphics.pdf.PdfRenderer
import android.graphics.pdf.PdfRendererPreV
import android.graphics.pdf.RenderParams
import android.graphics.pdf.content.PdfPageGotoLinkContent
import android.graphics.pdf.content.PdfPageLinkContent
import android.graphics.pdf.models.PageMatchBounds
import android.graphics.pdf.models.selection.PageSelection
import android.graphics.pdf.models.selection.SelectionBoundary
import android.os.ParcelFileDescriptor
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size

@SuppressLint("NewApi") // only made on Android 15 and newer
internal class NewPdf(
    lent: ParcelFileDescriptor,
    password: String?,
) : Pdf {
    private val pdf = PdfRenderer(lent, paramsFor(password))
    override val pages = pdf.pageCount
    override val hasWords = true

    override fun size(page: Int) = pdf.openPage(page).use { Size(it.width.toFloat(), it.height.toFloat()) }

    override fun draw(
        page: Int,
        into: Bitmap,
        scale: Float,
        from: Offset,
    ) = pdf.openPage(page).use { it.render(into, null, matrixOf(scale, from), forEyes()) }

    override fun find(
        page: Int,
        word: String,
    ) = pdf.openPage(page).use { it.searchText(word).areas() }

    override fun links(page: Int) = pdf.openPage(page).use { linksOf(it.linkContents, it.gotoLinks) }

    override fun choose(
        page: Int,
        from: Edge,
        to: Edge,
    ) = pdf.openPage(page).use { it.selectContent(from.forAndroid(), to.forAndroid())?.chosen(page) }

    override fun close() = pdf.close()
}

@SuppressLint("NewApi") // only made where the update of Android is on the phone
internal class UpdatedPdf(
    lent: ParcelFileDescriptor,
    password: String?,
) : Pdf {
    private val pdf = PdfRendererPreV(lent, paramsFor(password))
    override val pages = pdf.pageCount
    override val hasWords = true

    override fun size(page: Int) = pdf.openPage(page).use { Size(it.width.toFloat(), it.height.toFloat()) }

    override fun draw(
        page: Int,
        into: Bitmap,
        scale: Float,
        from: Offset,
    ) = pdf.openPage(page).use { it.render(into, null, matrixOf(scale, from), forEyes()) }

    override fun find(
        page: Int,
        word: String,
    ) = pdf.openPage(page).use { it.searchText(word).areas() }

    override fun links(page: Int) = pdf.openPage(page).use { linksOf(it.linkContents, it.gotoLinks) }

    override fun choose(
        page: Int,
        from: Edge,
        to: Edge,
    ) = pdf.openPage(page).use { it.selectContent(from.forAndroid(), to.forAndroid())?.chosen(page) }

    override fun close() = pdf.close()
}

@SuppressLint("NewApi")
private fun paramsFor(password: String?) = LoadParams.Builder().apply { password?.let(::setPassword) }.build()

@SuppressLint("NewApi")
private fun forEyes() = RenderParams.Builder(RenderParams.RENDER_MODE_FOR_DISPLAY).build()

private fun List<RectF>.areas() = map { Rect(it.left, it.top, it.right, it.bottom) }

@SuppressLint("NewApi")
@JvmName("areasOfFound")
private fun List<PageMatchBounds>.areas() = map { it.bounds.areas() }.filter { it.isNotEmpty() }

@SuppressLint("NewApi")
private fun linksOf(
    outside: List<PdfPageLinkContent>,
    inside: List<PdfPageGotoLinkContent>,
) = outside.map { PdfLink(it.bounds.areas(), it.uri.toString()) } +
    inside.map { PdfLink(it.bounds.areas(), null, it.destination.pageNumber, it.destination.yCoordinate) }

@SuppressLint("NewApi")
private fun Edge.forAndroid() =
    if (number == Edge.NONE) SelectionBoundary(Point(at.x.toInt(), at.y.toInt())) else SelectionBoundary(number)

@SuppressLint("NewApi")
private fun PageSelection.chosen(page: Int): Chosen? {
    val text = selectedTextContents.joinToString("") { it.text }
    val areas = selectedTextContents.flatMap { it.bounds.areas() }
    if (text.isBlank() || areas.isEmpty()) return null
    // The handles hang below the first and the last word
    val first = areas.first()
    val last = areas.last()
    val begin = if (start.isRtl) first.bottomRight else first.bottomLeft
    val end = if (stop.isRtl) last.bottomLeft else last.bottomRight
    return Chosen(page, text, areas, Edge(begin, start.index), Edge(end, stop.index))
}
