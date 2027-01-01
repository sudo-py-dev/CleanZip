package com.cleanfolder.app.files

import com.cleanfolder.app.engine.Bin
import com.cleanfolder.app.engine.Safe
import java.io.File

/** Files come first in each, and folders below them. */
enum class SortBy { NAME, NEWEST, BIGGEST, KIND }

/** How a folder is shown. */
data class Look(
    val sort: SortBy = SortBy.NAME,
    val hasHidden: Boolean = false,
) {
    internal val order: Comparator<Item>
        get() {
            val files = compareBy<Item> { it.isFolder }
            val names = compareBy<Item, String>(Natural) { it.file.name }
            return when (sort) {
                SortBy.NAME -> files
                SortBy.NEWEST -> files.thenByDescending { it.time }
                SortBy.BIGGEST -> files.thenByDescending { if (it.isFolder) 0 else it.amount }
                SortBy.KIND -> files.thenBy { it.kind }.thenBy { it.file.extension.lowercase() }
            }.then(names)
        }

    /** The bin and the safe folder have a page of their own. */
    internal fun shows(name: String) = name != Bin.FOLDER && name != Safe.FOLDER && (hasHidden || !name.startsWith("."))
}

/** How full a storage is, in bytes. */
data class Space(
    val used: Long,
    val all: Long,
)

/** Null when nobody can say. */
fun spaceOf(storage: File): Space? {
    val all = storage.totalSpace
    return if (all > 0) Space(all - storage.usableSpace, all) else null
}
