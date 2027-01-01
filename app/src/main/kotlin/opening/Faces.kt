package com.cleanzip.app.opening

import android.content.Context
import android.graphics.Bitmap
import android.util.LruCache
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.core.content.ContextCompat
import com.cleanzip.app.R
import com.cleanzip.app.files.Kind
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.ConcurrentHashMap

/** What stands for a file in a list: a small picture of what is in it, or the icon of the app that opens it. */
class Face(
    val picture: Bitmap,
    /** Of the file itself. */
    val isPreview: Boolean,
)

/** Finds the face of a file. [version] is a new number when all of them can be other ones now. */
interface Faces {
    val version: StateFlow<Int>

    /** At once, when it was found before. */
    fun known(
        name: String,
        file: File?,
    ): Face?

    /** Null: the kind of the file is all that can be shown. [file] is null for one that is still in an archive. */
    suspend fun find(
        name: String,
        file: File?,
    ): Face?
}

val LocalFaces = staticCompositionLocalOf<Faces?> { null }

/** Small pictures stay in the memory, and nothing is written on the phone. */
class PhoneFaces(
    private val context: Context,
    private val apps: Apps,
    private val chosen: () -> Map<String, String>,
    io: CoroutineDispatcher = Dispatchers.IO.limitedParallelism(AT_ONCE),
) : Faces {
    private val background = io
    private val now = MutableStateFlow(0)
    override val version: StateFlow<Int> = now

    private class Found(
        val face: Face?,
    )

    private val previews = LruCache<String, Found>(MOST)
    private val icons = ConcurrentHashMap<String, Found>()
    private val ours by lazy { ContextCompat.getDrawable(context, R.mipmap.ic_launcher)?.small() }

    /** Another app was chosen, or one came to the phone meanwhile. */
    fun lookAgain() {
        icons.clear()
        now.value += 1
    }

    override fun known(
        name: String,
        file: File?,
    ): Face? {
        val preview = if (file != null && hasPreview(name)) previews[file.path]?.face else null
        return preview ?: endingOf(name)?.let { icons[it] }?.face
    }

    override suspend fun find(
        name: String,
        file: File?,
    ): Face? =
        withContext(background) {
            if (file != null && hasPreview(name)) previewOf(file, Kind.of(name))?.let { return@withContext it }
            val ending = endingOf(name) ?: return@withContext null
            icons.getOrPut(ending) { Found(iconFor(name, ending)) }.face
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

    private fun iconFor(
        name: String,
        ending: String,
    ): Face? {
        val own = chosen()[ending]?.let(apps::find)
        val icon =
            when {
                own != null -> own.icon
                opensHere(name) -> ours
                else -> typeByName(name)?.let(::firstFor)?.icon
            }
        return icon?.let { Face(it, isPreview = false) }
    }

    /** The one that opens it without a question, or the first one that Android would offer. */
    private fun firstFor(type: String) = apps.usual(type)?.let(apps::find) ?: apps.all(type).firstOrNull()

    private companion object {
        const val AT_ONCE = 3
        const val MOST = 400
    }
}
