package com.cleanfolder.app.office

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import com.cleanfolder.app.files.stepFor

/** The pictures of an open file, as sharp as a screen needs them. The last ones stay in the memory. */
class OfficePictures(
    private val shots: Shots,
) {
    private val kept =
        object : LruCache<String, Bitmap>(MEMORY) {
            override fun sizeOf(
                key: String,
                value: Bitmap,
            ) = value.allocationByteCount
        }

    /** Null: it is broken, or a drawing that only Windows knows. */
    fun get(way: String): Bitmap? = kept[way] ?: read(way)?.also { kept.put(way, it) }

    private fun read(way: String): Bitmap? {
        val bytes = shots.bytes(way) ?: return null
        val facts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, facts)
        if (facts.outWidth <= 0 || facts.outHeight <= 0) return null
        val how = BitmapFactory.Options().apply { inSampleSize = stepFor(facts.outWidth, facts.outHeight, SIDE) }
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, how)
    }

    private companion object {
        const val MEMORY = 48_000_000
        const val SIDE = 1_200
    }
}
