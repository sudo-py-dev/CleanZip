package com.cleanfolder.app.desk

import com.cleanfolder.app.engine.Borrowed
import com.cleanfolder.app.engine.Lent
import com.cleanfolder.app.engine.Problem
import com.cleanfolder.app.files.Folders
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import kotlinx.coroutines.Job as Coroutine

/** An archive that is on its way from another app. [part] is null when nobody knows how big it is. */
data class Coming(
    val name: String,
    val part: Float?,
)

/** Brings an archive from another app to the desk. */
class Visiting internal constructor(
    private val now: MutableStateFlow<DeskState>,
    private val folders: Folders,
    private val borrowed: Borrowed,
    private val scope: CoroutineScope,
    private val io: CoroutineDispatcher,
    private val onCame: (File, String?) -> Unit,
    private val onLeft: () -> Unit,
) {
    private var bringing: Coroutine? = null // why: a newer archive makes the one before it useless

    /** The archive that the open one came out of, with its password. */
    private var outer: Pair<File, String?>? = null // why: Back leads there

    /** [inner] was in the open archive. It is a guest from there, and Back leads to the archive that is open now. */
    internal fun enter(
        inner: File,
        password: String?,
    ) {
        val opened = now.value.opened?.item
        // The copy of a guest is gone when its inner one is open, so Back leads to the one on the phone
        if (opened != null && !folders.isGuest(opened.parentFile)) outer = opened to password
        scope.launch {
            val copy = withContext(io) { borrowed.keep(inner) }
            now.update { it.copy(guest = copy.parentFile) }
            onCame(copy, null)
        }
    }

    fun bring(lent: Lent) {
        stop()
        outer = null
        now.update { it.copy(coming = Coming(lent.name, lent.size?.let { 0f }), notice = null, picked = null) }
        bringing =
            scope.launch {
                val work = this
                val result =
                    runCatching {
                        withContext(io) {
                            borrowed.take(lent, { !work.isActive }) { part ->
                                if (work.isActive) now.update { it.copy(coming = it.coming?.copy(part = part)) }
                            }
                        }
                    }
                // Stopped, and perhaps the next one is on its way already
                if (!isActive) return@launch
                now.update { it.copy(coming = null) }
                result.getOrNull()?.let { archive ->
                    now.update { it.copy(guest = archive.parentFile) }
                    onCame(archive, null)
                }
                val problem = result.exceptionOrNull() ?: return@launch
                now.update { it.copy(notice = Notice.Failed(problem as? Problem ?: Problem.CannotRead(lent.name))) }
            }
    }

    fun stop() {
        bringing?.cancel()
        now.update { it.copy(coming = null) }
    }

    /** The folder of a lent archive is of no use once the archive is closed. */
    internal fun leave() {
        val state = now.value
        if (state.opened != null || !folders.isGuest(state.folder)) return
        outer?.let { (archive, password) ->
            outer = null
            return onCame(archive, password)
        }
        val start = folders.start()
        now.update { it.copy(folder = start, items = null, group = null) }
        onLeft()
    }

    /** True when files of a lent archive are out. From now on they are the guests. */
    internal fun isOut(job: Job): Boolean {
        val made = job.ending?.made?.firstOrNull() ?: return false
        if (!folders.isGuest(job.file.parentFile)) return false
        now.update { it.copy(guest = made) }
        return true
    }
}
