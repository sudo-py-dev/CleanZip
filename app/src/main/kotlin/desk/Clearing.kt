package com.cleanfolder.app.desk

import com.cleanfolder.app.files.Folders
import com.cleanfolder.app.files.spaceOf
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Android clears the cache of all apps, and does not say how much it was. */
class Clearing internal constructor(
    private val now: MutableStateFlow<DeskState>,
    private val folders: Folders,
    private val scope: CoroutineScope,
    private val io: CoroutineDispatcher,
    private val onEnd: () -> Unit,
) {
    private var before = 0L // why: it is known only before, and told after

    /** Android is asked now. */
    fun begin() {
        now.update { it.rested() }
        before = freeNow()
    }

    /** It answered. The room is there a moment later. */
    fun end() {
        scope.launch {
            delay(MOMENT)
            val freed = withContext(io) { freeNow() } - before
            now.update { it.copy(notice = Notice.Freed(freed.coerceAtLeast(0))) }
            onEnd()
        }
    }

    private fun freeNow() =
        folders
            .storages()
            .firstOrNull()
            ?.let(::spaceOf)
            ?.run { all - used } ?: 0

    private companion object {
        const val MOMENT = 1_000L
    }
}
