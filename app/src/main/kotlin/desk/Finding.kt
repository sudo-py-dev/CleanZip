package com.cleanfolder.app.desk

import com.cleanfolder.app.files.Folders
import com.cleanfolder.app.files.Group
import com.cleanfolder.app.files.Item
import com.cleanfolder.app.files.Wanted
import com.cleanfolder.app.files.find
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File
import kotlinx.coroutines.Job as Coroutine

/** A search, and what it found until now. */
data class Found(
    /** Where the person was. */
    val folder: File?,
    val isEverywhere: Boolean = folder == null,
    val text: String = "",
    /** Null: of every kind, and folders too. */
    val group: Group? = null,
    val items: List<Item> = emptyList(),
    val isBusy: Boolean = false,
    /** Only the first ones are shown. */
    val hasMore: Boolean = false,
) {
    fun holds(item: Item) = group == null || !item.isFolder && group.holds(item.file.name)

    /** It is where the person searches, and of this kind. */
    fun reaches(item: Item) = holds(item) && (isEverywhere || folder == null || item.file.startsWith(folder))
}

/** Looks for files by their names. */
class Finding internal constructor(
    private val folders: Folders,
    private val scope: CoroutineScope,
    private val io: CoroutineDispatcher,
) {
    private val now = MutableStateFlow<Found?>(null)

    /** Null: nobody is searching. */
    val state: StateFlow<Found?> = now.asStateFlow()

    private var looking: Coroutine? = null // why: a newer word makes the look before it useless

    fun begin(folder: File?) = now.update { Found(folder) }

    fun leave() {
        looking?.cancel()
        now.update { null }
    }

    fun type(text: String) = look { it.copy(text = text) }

    fun everywhere(isOn: Boolean) = look { it.copy(isEverywhere = isOn) }

    fun only(group: Group?) = look { it.copy(group = group) }

    private fun look(change: (Found) -> Found) {
        looking?.cancel()
        val found = change(now.value ?: return)
        val wanted = Wanted(found.text)
        // The old ones stay until there are new ones
        val items = if (wanted.isEmpty) emptyList() else found.items.filter(found::holds)
        now.update { found.copy(items = items, isBusy = !wanted.isEmpty, hasMore = false) }
        if (wanted.isEmpty) return
        looking = scope.launch(io) { search(found, wanted) }
    }

    private suspend fun search(
        asked: Found,
        wanted: Wanted,
    ) = coroutineScope {
        // Never into the answer for a newer word
        fun tell(change: (Found) -> Found) =
            now.update {
                val isSame =
                    it?.text == asked.text && it.isEverywhere == asked.isEverywhere && it.group == asked.group
                if (it != null && isSame) change(it) else it
            }
        delay(TYPING_MS)
        val start = if (asked.isEverywhere) null else asked.folder
        val all =
            folders.find(
                start,
                wanted,
                MOST,
                { !isActive },
                asked::holds,
            ) { items -> tell { it.copy(items = items) } }
        if (isActive) tell { it.copy(items = all.take(MOST), isBusy = false, hasMore = all.size > MOST) }
    }

    private companion object {
        const val TYPING_MS = 200L // the next letter comes before that
        const val MOST = 500
    }
}
