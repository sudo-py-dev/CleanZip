package com.cleanfolder.app.opening

import android.content.Context
import android.graphics.Bitmap
import android.util.LruCache
import androidx.compose.runtime.staticCompositionLocalOf
import com.cleanfolder.app.files.Kind
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/** A small picture of what is in a file, in the place of the icon of its kind. */
class Face(
    val picture: Bitmap,
    /** Otherwise it is the icon of the app that the file installs. */
    val isPreview: Boolean,
)

/** Finds the face of a file. [name] is what it is called, also when it waits in the bin under another one. */
interface Faces {
    /** At once, when it was found before. */
    fun known(
        name: String,
        file: File,
    ): Face?

    /** Null: the kind of the file is all that can be shown. [isBig]: for a picture that is more than an icon. */
    suspend fun find(
        name: String,
        file: File,
        isBig: Boolean = false,
    ): Face?
}

val LocalFaces = staticCompositionLocalOf<Faces?> { null }

/** Small pictures stay in the memory, and nothing is written on the phone. */
class PhoneFaces(
    private val context: Context,
    io: CoroutineDispatcher = Dispatchers.IO.limitedParallelism(AT_ONCE),
) : Faces {
    private val background = io

    private class Found(
        val face: Face?,
    )

    private val previews = LruCache<String, Found>(MOST)

    /** They need more room, so it is counted in bytes. */
    private val bigs =
        object : LruCache<String, Face>((Runtime.getRuntime().maxMemory() / PART_FOR_BIGS).toInt()) {
            override fun sizeOf(
                key: String,
                face: Face,
            ) = face.picture.byteCount
        }

    override fun known(
        name: String,
        file: File,
    ): Face? = if (hasPreview(name)) previews[file.path]?.face else null

    override suspend fun find(
        name: String,
        file: File,
        isBig: Boolean,
    ): Face? =
        withContext(background) {
            when {
                !hasPreview(name) -> null
                isBig -> bigOf(file, Kind.of(name))
                else -> previewOf(file, Kind.of(name))
            }
        }

    private fun bigOf(
        file: File,
        kind: Kind,
    ): Face? {
        val stamp = stampOf(file)
        bigs[stamp]?.let { return it }
        val picture = context.previewOf(file, kind, Detail.TILE) ?: return null
        return Face(picture, isPreview = kind != Kind.APP).also { bigs.put(stamp, it) }
    }

    private fun stampOf(file: File) = "${file.path} ${file.length()} ${file.lastModified()}"

    private fun previewOf(
        file: File,
        kind: Kind,
    ): Face? {
        val key = file.path
        val stamp = stampOf(file)
        // Something else can be there now under this name
        previews[stamp]?.let { return it.face }
        val picture = context.previewOf(file, kind)
        val found = Found(picture?.let { Face(it, isPreview = kind != Kind.APP) })
        previews.put(stamp, found)
        previews.put(key, found)
        return found.face
    }

    private companion object {
        const val AT_ONCE = 3
        const val MOST = 400
        const val PART_FOR_BIGS = 10
    }
}
