package com.cleanfolder.app.engine

import java.io.File
import java.nio.file.Files

/** A file or folder that goes into an archive, and how it was when the work began. */
internal class Thing(
    val file: File,
    /** Its way inside of the archive. */
    val path: String,
) {
    val isFolder = file.isDirectory
    val size = if (isFolder) 0L else file.length()
    val time = file.lastModified()

    fun isUnchanged() = file.length() == size && file.lastModified() == time

    companion object {
        /** It can lead in a circle. */
        private fun File.isLink() = Files.isSymbolicLink(toPath())

        /**
         * All of [sources] with what is in them, also what is hidden. Throws when one cannot be read: an archive that
         * lacks a file, and nobody knows it, is worse than none.
         */
        fun all(
            sources: List<File>,
            into: String = "",
        ): List<Thing> {
            val found = ArrayList<Thing>()
            val open =
                ArrayDeque(
                    sources.asReversed().map {
                        Thing(
                            it,
                            into.ifEmpty { null }?.let { way -> "$way/" }.orEmpty() + it.name,
                        )
                    },
                )
            while (open.isNotEmpty()) {
                val thing = open.removeLast()
                if (!thing.file.canRead()) throw Problem.CannotRead(thing.file.name)
                found += thing
                if (!thing.isFolder) continue
                val inside = thing.file.listFiles() ?: throw Problem.CannotRead(thing.file.name)
                inside
                    .filter { !Halves.isHalf(it.name) && !it.isLink() }
                    .sortedByDescending { it.name }
                    .forEach { open += Thing(it, "${thing.path}/${it.name}") }
            }
            return found
        }

        /** What is new takes the place of an old file with the same way. */
        fun join(
            old: List<Thing>,
            new: List<Thing>,
        ): List<Thing> {
            val ways = new.map { it.path }.toSet()
            return old.filter { it.path !in ways } + new
        }
    }
}

/** How much is in [sources]. Null when one of them cannot be read. */
fun sizeOf(sources: List<File>): Amount? =
    try {
        val things = Thing.all(sources)
        Amount(things.count { !it.isFolder }, things.sumOf { it.size })
    } catch (_: Problem) {
        null
    }

class Amount(
    val files: Int,
    val bytes: Long,
)
