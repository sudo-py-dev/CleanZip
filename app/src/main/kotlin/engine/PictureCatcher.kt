package com.cleanfolder.app.engine

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.cleanfolder.app.files.stepFor
import net.sf.sevenzipjbinding.ExtractAskMode
import net.sf.sevenzipjbinding.ExtractOperationResult
import net.sf.sevenzipjbinding.IArchiveExtractCallback
import net.sf.sevenzipjbinding.ICryptoGetTextPassword
import net.sf.sevenzipjbinding.ISequentialOutStream
import java.io.ByteArrayOutputStream

/** Reads a few photos out of an archive into the memory. Nothing is written on the phone. */
internal class PictureCatcher(
    private val password: String?,
    private val isWanted: () -> Boolean,
    private val onPicture: (Int, Bitmap) -> Unit,
) : IArchiveExtractCallback,
    ICryptoGetTextPassword {
    private var index = 0 // why: the engine names the file first, and says later that it is done
    private val data = ByteArrayOutputStream()

    override fun cryptoGetTextPassword() = password.orEmpty()

    override fun setTotal(total: Long) = Unit

    override fun setCompleted(done: Long) = goOn()

    override fun prepareOperation(mode: ExtractAskMode) = Unit

    private fun goOn() {
        if (!isWanted()) throw Enough()
    }

    override fun getStream(
        index: Int,
        mode: ExtractAskMode,
    ): ISequentialOutStream? {
        goOn()
        this.index = index
        data.reset()
        if (mode != ExtractAskMode.EXTRACT) return null
        return ISequentialOutStream { bytes ->
            if (data.size() + bytes.size > MOST_BYTES) throw Enough() // it is bigger than it said
            data.write(bytes)
            bytes.size
        }
    }

    override fun setOperationResult(result: ExtractOperationResult) {
        if (result != ExtractOperationResult.OK || data.size() == 0) return
        small(data.toByteArray())?.let { onPicture(index, it) }
    }

    companion object {
        private const val MOST = 4
        private const val MOST_BYTES = 20_000_000
        private const val SIDE = 240

        /** The first photos that are not too big, out of [wanted]. */
        fun choose(
            contents: Contents,
            wanted: Set<Int>,
        ) = contents.files
            .filter { it.index in wanted && Names.isPicture(it.path) && (it.size ?: Long.MAX_VALUE) in 1..MOST_BYTES }
            .take(MOST)

        private fun small(data: ByteArray): Bitmap? {
            val look = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(data, 0, data.size, look)
            val step = stepFor(look.outWidth, look.outHeight, SIDE)
            val options = BitmapFactory.Options().apply { inSampleSize = step }
            return try {
                BitmapFactory.decodeByteArray(data, 0, data.size, options)
            } catch (_: OutOfMemoryError) {
                null // why: a strange picture is no reason to end the app
            }
        }
    }
}
