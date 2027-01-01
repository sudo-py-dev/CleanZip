package com.cleanfolder.app.pdf

import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import kotlin.concurrent.thread

/** Gives a PDF as it is to the print page of Android, which asks for the printer and the pages. */
class Printing(
    private val file: File,
    private val pages: Int,
) : PrintDocumentAdapter() {
    override fun onLayout(
        old: PrintAttributes?,
        new: PrintAttributes?,
        stop: CancellationSignal?,
        answer: LayoutResultCallback,
        extras: Bundle?,
    ) {
        if (stop?.isCanceled == true) return answer.onLayoutCancelled()
        val about =
            PrintDocumentInfo
                .Builder(file.name)
                .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                .setPageCount(pages)
                .build()
        answer.onLayoutFinished(about, old == null)
    }

    override fun onWrite(
        wanted: Array<out PageRange>?,
        goal: ParcelFileDescriptor,
        stop: CancellationSignal?,
        answer: WriteResultCallback,
    ) {
        thread(name = "print") {
            try {
                file.inputStream().use { from ->
                    // Android closes the goal itself
                    val to = FileOutputStream(goal.fileDescriptor)
                    val part = ByteArray(PART)
                    generateSequence { from.read(part).takeIf { it >= 0 && stop?.isCanceled != true } }
                        .forEach { to.write(part, 0, it) }
                }
                if (stop?.isCanceled == true) {
                    answer.onWriteCancelled()
                } else {
                    answer.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                }
            } catch (_: IOException) {
                answer.onWriteFailed(null)
            }
        }
    }

    private companion object {
        const val PART = 65_536
    }
}
