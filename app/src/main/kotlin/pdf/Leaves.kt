package com.cleanfolder.app.pdf

import android.graphics.Bitmap
import android.graphics.Color
import android.util.LruCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.core.graphics.createBitmap
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.IOException
import kotlin.math.ceil
import kotlin.math.sqrt

/** The pages of an open PDF. Many can ask at once, and they wait for each other. Null: this page is broken. */
class Leaves(
    private val pdf: Pdf,
    private val io: CoroutineDispatcher,
) {
    val count = pdf.pages
    val hasWords = pdf.hasWords
    private val turn = Mutex()
    private var isClosed = false // why: a page can still be asked for after the person has left
    private val sizes = arrayOfNulls<Size>(count)
    private val drawn =
        object : LruCache<Int, Bitmap>(MEMORY) {
            override fun sizeOf(
                key: Int,
                value: Bitmap,
            ) = value.allocationByteCount
        }

    /** Known at once, or not yet. */
    fun sizeNow(page: Int) = sizes.getOrNull(page)

    suspend fun size(page: Int): Size? =
        sizes[page] ?: ask { pdf -> pdf.size(page).takeIf { it.minDimension > 0 }?.also { sizes[page] = it } }

    /** The whole page, this many pixels wide, if there is memory for it. */
    suspend fun whole(
        page: Int,
        width: Int,
    ): Bitmap? {
        drawn[page]?.takeIf { it.width >= width || it.width * it.height >= MOST * ALMOST }?.let { return it }
        val size = size(page) ?: return null
        val scale = scaleFor(size, width / size.width, MOST)
        return part(page, scale, Rect(Offset.Zero, size * scale))?.also { drawn.put(page, it) }
    }

    /** The page in this [scale], and of it only this [part]. */
    suspend fun part(
        page: Int,
        scale: Float,
        part: Rect,
    ): Bitmap? =
        ask { pdf ->
            val picture =
                createBitmap(ceil(part.width).toInt().coerceAtLeast(1), ceil(part.height).toInt().coerceAtLeast(1))
            picture.eraseColor(Color.WHITE)
            pdf.draw(page, picture, scale, part.topLeft)
            picture
        }

    suspend fun find(
        page: Int,
        word: String,
    ) = ask { it.find(page, word) }.orEmpty()

    suspend fun links(page: Int) = if (hasWords) ask { it.links(page) }.orEmpty() else emptyList()

    suspend fun choose(
        page: Int,
        from: Edge,
        to: Edge,
    ) = ask { it.choose(page, from, to) }

    /** For a picture that a person keeps: about as sharp as a printer. */
    suspend fun picture(page: Int): Bitmap? {
        val size = size(page) ?: return null
        val scale = scaleFor(size, SHARP, MOST_TO_KEEP)
        return part(page, scale, Rect(Offset.Zero, size * scale))
    }

    private suspend fun <T> ask(how: (Pdf) -> T): T? =
        withContext(io) {
            turn.withLock {
                if (isClosed) return@withLock null
                try {
                    how(pdf)
                } catch (_: IOException) {
                    null
                } catch (_: IllegalStateException) {
                    null // a page that Android cannot load
                } catch (_: IllegalArgumentException) {
                    null
                } catch (_: OutOfMemoryError) {
                    drawn.evictAll()
                    null
                }
            }
        }

    suspend fun close() =
        withContext(io) {
            turn.withLock {
                if (!isClosed) pdf.close()
                isClosed = true
                drawn.evictAll()
            }
        }

    companion object {
        private const val MEMORY = 64_000_000
        private const val MOST = 6_000_000f
        private const val MOST_TO_KEEP = 20_000_000f
        private const val ALMOST = 0.98f

        /** 216 dots in an inch, for a PDF has 72. */
        private const val SHARP = 3f

        /** [wanted], or as much of it as [most] pixels allow. */
        internal fun scaleFor(
            size: Size,
            wanted: Float,
            most: Float,
        ) = wanted.coerceAtMost(sqrt(most / (size.width * size.height)))
    }
}
