package com.cleanzip.app.desk

import com.cleanzip.app.files.Folders
import com.cleanzip.app.files.Item
import com.cleanzip.app.files.spaceOf
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/** Reads a folder: first the names at once, then how much is in each. */
internal class Shelf(
    private val folders: Folders,
    private val now: MutableStateFlow<DeskState>,
    private val scope: CoroutineScope,
    private val io: CoroutineDispatcher,
    private val onGone: (start: File?) -> Unit,
) {
    private var reading: Job? = null // why: a newer look at a folder makes the older one useless

    /** The open folder once more, because something in it is new. */
    fun again() = read(now.value.folder)

    fun read(folder: File?) {
        reading?.cancel()
        reading =
            scope.launch {
                val items = withContext(io) { folders.list(folder) } ?: return@launch goToStart(folder)
                show(folder, items)
                val space = withContext(io) { folder?.let(folders::storageOf)?.let(::spaceOf) }
                now.update { if (it.folder == folder) it.copy(space = space) else it }
                show(folder, withContext(io) { folders.counted(items) })
            }
    }

    private fun show(
        folder: File?,
        items: List<Item>,
    ) = now.update { if (it.folder == folder) it.copy(items = items) else it }

    /** The folder was deleted meanwhile. */
    private fun goToStart(gone: File?) {
        val start = folders.home()
        if (start != gone) onGone(start) else show(gone, emptyList())
    }
}
