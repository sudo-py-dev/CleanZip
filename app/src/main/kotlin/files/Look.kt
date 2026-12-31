package com.cleanzip.app.files

import com.cleanzip.app.engine.Bin
import java.io.File

/** Folders come first in each. */
enum class SortBy { NAME, NEWEST, BIGGEST, KIND }

/** How a folder is shown. */
data class Look(
    val sort: SortBy = SortBy.NAME,
    val hasHidden: Boolean = false,
) {
    internal val order: Comparator<Item>
        get() {
            val folders = compareBy<Item> { !it.isFolder }
            val names = compareBy<Item, String>(Natural) { it.file.name }
            return when (sort) {
                SortBy.NAME -> folders
                SortBy.NEWEST -> folders.thenByDescending { it.time }
                SortBy.BIGGEST -> folders.thenByDescending { if (it.isFolder) 0 else it.amount }
                SortBy.KIND -> folders.thenBy { it.kind }.thenBy { it.file.extension.lowercase() }
            }.then(names)
        }

    /** The bin has a page of its own. */
    internal fun shows(name: String) = name != Bin.FOLDER && (hasHidden || !name.startsWith("."))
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
