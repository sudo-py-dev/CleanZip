package com.cleanfolder.app.desk

import com.cleanfolder.app.files.Item
import com.cleanfolder.app.files.Kind
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.io.File

/** The photos and videos of one place, and the one that is shown big. */
data class Shown(
    val items: List<Item>,
    val at: Int,
    /** False for what is still in an archive, or belongs to another app. */
    val canChange: Boolean,
) {
    val item get() = items[at]
}

/** Shows photos and videos big, one after the other. */
class Showing internal constructor(
    private val desk: MutableStateFlow<DeskState>,
    private val picking: Picking,
    private val carrying: Carrying,
) {
    private val now = MutableStateFlow<Shown?>(null)
    val state: StateFlow<Shown?> = now.asStateFlow()

    /** [among] is the list in which it stands. */
    fun open(
        file: File,
        among: List<Item>,
        canChange: Boolean,
    ) {
        val all = among.filter { it.kind.canBeShown }
        val at = all.indexOfFirst { it.file == file }
        if (at >= 0) now.value = Shown(all, at, canChange)
    }

    /** It came out of an archive, and nothing is beside it. */
    fun openAlone(file: File) =
        open(file, listOf(Item(file, Kind.of(file.name), file.length(), file.lastModified())), canChange = false)

    fun turnTo(at: Int) = now.update { it?.copy(at = at.coerceIn(it.items.indices)) }

    fun leave() {
        now.value = null
    }

    /** It asks first. Then the next one is shown, and after the last one the list. */
    fun delete() {
        val item = changeable() ?: return
        picking.delete(listOf(item)) { now.update { it?.without(item) } }
    }

    private fun Shown.without(item: Item): Shown? {
        val rest = items - item
        return if (rest.isEmpty()) null else copy(items = rest, at = at.coerceAtMost(rest.lastIndex))
    }

    fun rename(name: String) {
        val item = changeable() ?: return
        val new = picking.rename(item.file, name) ?: return
        now.update { shown -> shown?.copy(items = shown.items.map { if (it == item) it.copy(file = new) else it }) }
    }

    /** Into the tray, and back to the folders to choose the place. */
    fun take(isMove: Boolean) {
        val item = changeable() ?: return
        carrying.take(listOf(item.file), isMove)
        leave()
    }

    private fun changeable(): Item? {
        desk.update { it.copy(notice = null) }
        return now.value?.takeIf { it.canChange }?.item
    }
}

val Kind.canBeShown get() = this == Kind.PICTURE || this == Kind.MOVIE
