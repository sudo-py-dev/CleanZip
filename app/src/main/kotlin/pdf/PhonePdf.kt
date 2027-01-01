package com.cleanfolder.app.pdf

import android.graphics.Bitmap
import android.graphics.Matrix
import android.graphics.pdf.PdfRenderer
import android.os.Build
import android.os.ParcelFileDescriptor
import android.os.ext.SdkExtensions
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import java.io.File
import java.io.IOException

/** The PDF reader of Android itself. It has three of them, and this knows which one the phone has. */
object PhonePdf {
    /** With this update Android 12 to 14 got the reader of Android 15. */
    private const val WITH_WORDS = 13

    private val isUpdated by lazy {
        Build.VERSION.SDK_INT in Build.VERSION_CODES.S..Build.VERSION_CODES.UPSIDE_DOWN_CAKE &&
            SdkExtensions.getExtensionVersion(Build.VERSION_CODES.S) >= WITH_WORDS
    }

    /** Only with it a locked one can be opened. */
    val knowsPasswords get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM || isUpdated

    /** Throws [PdfLocked] when it needs a password, or another one, and an [IOException] when it is broken. */
    fun open(
        file: File,
        password: String?,
    ): Pdf {
        val lent = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
        return try {
            when {
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM -> NewPdf(lent, password)
                isUpdated -> UpdatedPdf(lent, password)
                else -> OldPdf(PdfRenderer(lent))
            }
        } catch (_: SecurityException) {
            lent.close()
            throw PdfLocked()
        } catch (problem: IOException) {
            lent.close()
            throw problem
        } catch (problem: IllegalArgumentException) {
            lent.close()
            throw IOException(problem)
        }
    }
}

internal fun matrixOf(
    scale: Float,
    from: Offset,
) = Matrix().apply {
    setScale(scale, scale)
    postTranslate(-from.x, -from.y)
}

/** Android 8 and newer: pictures of the pages, and nothing else. */
private class OldPdf(
    private val pdf: PdfRenderer,
) : Pdf {
    override val pages = pdf.pageCount
    override val hasWords = false

    override fun size(page: Int) = pdf.openPage(page).use { Size(it.width.toFloat(), it.height.toFloat()) }

    override fun draw(
        page: Int,
        into: Bitmap,
        scale: Float,
        from: Offset,
    ) = pdf.openPage(page).use {
        it.render(into, null, matrixOf(scale, from), PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
    }

    override fun find(
        page: Int,
        word: String,
    ) = emptyList<List<Rect>>()

    override fun links(page: Int) = emptyList<PdfLink>()

    override fun choose(
        page: Int,
        from: Edge,
        to: Edge,
    ) = null

    override fun close() = pdf.close()
}
