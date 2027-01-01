package com.cleanfolder.app.desk

import com.cleanfolder.app.files.Folders
import com.cleanfolder.app.files.Group
import com.cleanfolder.app.files.Item
import com.cleanfolder.app.files.gather
import com.cleanfolder.app.files.spaceOf
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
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

    /** The open folder, also once more, because something in it is new. */
    fun again() {
        reading?.cancel()
        val folder = now.value.folder
        val group = now.value.group
        if (group != null) return gather(group)
        reading =
            scope.launch {
                val items = withContext(io) { folders.list(folder) } ?: return@launch goToStart(folder)
                show(folder, items)
                val space = withContext(io) { folder?.let(folders::storageOf)?.let(::spaceOf) }
                now.update { if (it.folder == folder) it.copy(space = space) else it }
                show(folder, withContext(io) { folders.counted(items) })
            }
    }

    /** What was shown stays until there is something new. */
    private fun gather(group: Group) {
        reading =
            scope.launch {
                val items = withContext(io) { folders.gather(group) { !isActive } } ?: return@launch
                now.update { if (it.group == group) it.copy(items = items, space = null) else it }
            }
    }

    private fun show(
        folder: File?,
        items: List<Item>,
    ) = now.update { if (it.folder == folder && it.group == null) it.copy(items = items) else it }

    /** The folder was deleted meanwhile. */
    private fun goToStart(gone: File?) {
        val start = folders.start()
        if (start != gone) onGone(start) else show(gone, emptyList())
    }
}
