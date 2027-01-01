package com.cleanfolder.app.engine

import java.io.File
import java.nio.file.Files

/** A file in the safe folder. */
data class Kept(
    /** Where it lies closed, under a name that says nothing. */
    val file: File,
    /** Contracts/House.pdf */
    val way: String,
    /** Where it was on the phone. */
    val home: File,
    val size: Long,
    val time: Long,
    /** A folder with nothing in it. The others are known by their files. */
    val isFolder: Boolean = false,
) {
    val name get() = way.substringAfterLast('/')
}

/** How putting in or taking out ended. [left] could not be, and is still where it was. */
class Passed(
    val made: List<File>,
    val files: Int,
    val left: List<String>,
    val isStopped: Boolean,
)

/** One file on its way in, and the chosen thing that it belongs to. */
internal class Goer(
    val file: File,
    val top: File,
    val below: String,
)

/** Its files, and the folders that have nothing in them. Never what a link leads to. */
internal fun goersIn(top: File): List<Goer> =
    top
        .walk()
        .onEnter { !Files.isSymbolicLink(it.toPath()) }
        .filter { it.isFile || (it.isDirectory && it.list()?.isEmpty() == true) }
        .map { Goer(it, top, it.path.removePrefix(top.path)) }
        .toList()

/** Only empty folders can be deleted this way. */
internal fun prune(top: File) = top.walkBottomUp().filter { it.isDirectory }.forEach { it.delete() }

/** Contracts becomes Contracts (2). */
internal fun freeWay(
    name: String,
    isTaken: (String) -> Boolean,
): String {
    if (!isTaken(name)) return name
    val ending = Names.endingOf(name).takeIf { it != name }.orEmpty()
    return generateSequence(
        2,
    ) { it + 1 }.map { "${name.removeSuffix(ending)} ($it)$ending" }.first { !isTaken(it) }
}
