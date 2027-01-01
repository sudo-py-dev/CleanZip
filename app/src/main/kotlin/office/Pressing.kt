package com.cleanfolder.app.office

import android.graphics.pdf.PdfDocument
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import java.io.FileOutputStream
import java.io.IOException
import kotlin.concurrent.thread

/** Gives an open file to the print page of Android, which asks for the printer, the paper and the pages. */
class Pressing(
    private val name: String,
    private val press: Press,
) : PrintDocumentAdapter() {
    private var size = A4 // why: a person can choose another paper
    private var count = 0 // why: then it needs more pages, or less

    override fun onLayout(
        old: PrintAttributes?,
        new: PrintAttributes,
        stop: CancellationSignal?,
        answer: LayoutResultCallback,
        extras: Bundle?,
    ) {
        thread(name = "lay") {
            val media = new.mediaSize
            size = if (media == null) A4 else media.widthMils * POINT to media.heightMils * POINT
            count = synchronized(press) { press.lay(size.first, size.second) }
            if (stop?.isCanceled == true) return@thread answer.onLayoutCancelled()
            val about =
                PrintDocumentInfo
                    .Builder(name)
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .setPageCount(count)
                    .build()
            answer.onLayoutFinished(about, old != new)
        }
    }

    override fun onWrite(
        wanted: Array<out PageRange>,
        goal: ParcelFileDescriptor,
        stop: CancellationSignal?,
        answer: WriteResultCallback,
    ) {
        thread(name = "press") {
            val pages = (0 until count).filter { page -> wanted.any { page in it.start..it.end } }
            val paper = PdfDocument()
            try {
                pages.takeWhile { stop?.isCanceled != true }.forEach { add(paper, it) }
                if (stop?.isCanceled == true) return@thread answer.onWriteCancelled()
                // Android closes the goal itself
                paper.writeTo(FileOutputStream(goal.fileDescriptor))
                answer.onWriteFinished(pages.map { PageRange(it, it) }.toTypedArray())
            } catch (_: IOException) {
                answer.onWriteFailed(null)
            } catch (_: IllegalStateException) {
                answer.onWriteFailed(null) // the person left the file meanwhile
            } finally {
                paper.close()
            }
        }
    }

    private fun add(
        paper: PdfDocument,
        page: Int,
    ) {
        val about = PdfDocument.PageInfo.Builder(size.first.toInt(), size.second.toInt(), page + 1).create()
        val sheet = paper.startPage(about)
        try {
            synchronized(press) { press.draw(page, sheet.canvas) }
        } finally {
            paper.finishPage(sheet)
        }
    }

    private companion object {
        val A4 = 595f to 842f

        /** A mil is the thousandth part of an inch, and a point the 72nd. */
        const val POINT = 0.072f
    }
}
