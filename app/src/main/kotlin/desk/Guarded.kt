package com.cleanfolder.app.desk

import com.cleanfolder.app.engine.Kept
import com.cleanfolder.app.files.Kind
import com.cleanfolder.app.files.Natural
import java.io.File

/** What the page of the safe folder shows. */
data class Guarded(
    /** Null while nobody looked yet. */
    val isMade: Boolean? = null,
    /** All that is in it. Null while it is locked. */
    val kept: List<Kept>? = null,
    /** The folder that is open in it, such as Contracts/Old. Empty: the first one. */
    val way: String = "",
    /** Files by their way. A folder is chosen by the files in it. */
    val chosen: Set<String> = emptySet(),
    /** The password is tried, which takes a moment on purpose. */
    val isBusy: Boolean = false,
    val isWrong: Boolean = false,
    /** To write down now. It is shown only once, and counts when the person says that it is written. */
    val code: String? = null,
    /** Another one opens it already, so this one can also be left. */
    val hadCode: Boolean = false,
    /** They go in as soon as it is open. */
    val waiting: List<File> = emptyList(),
    /** One file is on its way, to be looked at. */
    val taking: Coming? = null,
    /** The finger opens it. */
    val hasFinger: Boolean = false,
    /** It could. */
    val canHaveFinger: Boolean = false,
) {
    val isOpen get() = kept != null
    val size get() = kept.orEmpty().sumOf { it.size }
    val count get() = kept.orEmpty().count { !it.isFolder }

    /** Files first, and folders below them, as everywhere. */
    val lines: List<SafeLine> by lazy { linesIn(way) }

    /** All that has this in its name, wherever it is. */
    fun search(wanted: (String) -> Boolean) =
        kept
            .orEmpty()
            .filter { !it.isFolder && wanted(it.name) }
            .map { SafeLine(it.way, listOf(it), isFolder = false) }
            .sortedWith(order)

    private fun linesIn(folder: String): List<SafeLine> {
        val start = if (folder.isEmpty()) "" else "$folder/"
        return kept
            .orEmpty()
            .filter { it.way.startsWith(start) }
            .groupBy { start + it.way.removePrefix(start).substringBefore('/') }
            .map { (way, all) -> SafeLine(way, all, isFolder = all.any { it.way != way || it.isFolder }) }
            .sortedWith(order)
    }

    private companion object {
        val order = compareBy<SafeLine> { it.isFolder }.then(compareBy(Natural) { it.name })
    }
}

/** A file in the safe folder, or a folder with [all] that is below it. */
class SafeLine(
    val way: String,
    val all: List<Kept>,
    val isFolder: Boolean,
) {
    val name get() = way.substringAfterLast('/')
    val kind get() = if (isFolder) Kind.FOLDER else Kind.of(name)
    val size get() = all.sumOf { it.size }
    val time get() = all.maxOf { it.time }
    val files get() = all.count { !it.isFolder }
}
