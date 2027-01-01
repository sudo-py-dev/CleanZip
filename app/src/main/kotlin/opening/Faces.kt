package com.cleanzip.app.opening

import android.content.Context
import android.graphics.Bitmap
import android.util.LruCache
import androidx.compose.runtime.staticCompositionLocalOf
import com.cleanzip.app.files.Kind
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

    /** Null: the kind of the file is all that can be shown. */
    suspend fun find(
        name: String,
        file: File,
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

    override fun known(
        name: String,
        file: File,
    ): Face? = if (hasPreview(name)) previews[file.path]?.face else null

    override suspend fun find(
        name: String,
        file: File,
    ): Face? =
        withContext(background) {
            if (hasPreview(name)) previewOf(file, Kind.of(name)) else null
        }

    private fun previewOf(
        file: File,
        kind: Kind,
    ): Face? {
        val key = file.path
        val stamp = "$key ${file.length()} ${file.lastModified()}"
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
    }
}
