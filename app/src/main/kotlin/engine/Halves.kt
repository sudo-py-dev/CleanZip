package com.cleanfolder.app.engine

import java.io.File
import java.io.FileOutputStream

/**
 * Work writes under a name that nobody sees, and what is whole gets its real name. The names are in [list], so when the
 * phone turns off meanwhile, the next start of the app removes what was left.
 */
class Halves(
    private val list: File,
) {
    /** The half file, and the name that a person knows the work by. */
    private val open = LinkedHashMap<File, String>()

    @Synchronized
    fun begin(
        folder: File,
        name: String,
    ): File {
        val half = generateSequence(1) { it + 1 }.map { folder.resolve("$START$it$END") }.first { isFree(it) }
        open[half] = name
        save(left() + (half to name))
        return half
    }

    @Synchronized
    fun end(half: File) {
        remove(half)
        open -= half
        save(left() - half)
    }

    /** Only what an earlier start of the app left. Gives the names of the work that was not finished. */
    @Synchronized
    fun clean(): List<String> {
        val left = left() - open.keys
        val there = left.filterKeys { it.parentFile?.isDirectory == true } // a card can be out now, and come back
        there.keys.forEach(::remove)
        if (there.isNotEmpty()) save(left() - there.keys)
        return there.values.toList()
    }

    private fun isFree(half: File) = half !in open && !half.exists() && !partOf(half, 1).exists()

    /** With its parts, when it is split. Never anything else, whatever is in the list. */
    private fun remove(half: File) {
        if (!half.name.startsWith(START) || !half.name.endsWith(END)) return
        half.deleteRecursively()
        generateSequence(1) { it + 1 }.map { partOf(half, it) }.takeWhile { it.exists() }.forEach { it.delete() }
    }

    private fun left(): Map<File, String> {
        if (!list.isFile) return emptyMap()
        val words = list.readText().split(BETWEEN)
        return words.chunked(2).filter { it.size == 2 }.associate { (path, name) -> File(path) to name }
    }

    private fun save(all: Map<File, String>) {
        list.absoluteFile.parentFile?.mkdirs()
        FileOutputStream(list).use { out ->
            out.write(all.entries.joinToString("") { "${it.key.path}$BETWEEN${it.value}$BETWEEN" }.toByteArray())
            out.fd.sync() // it is needed exactly when the phone turns off
        }
    }

    companion object {
        private const val START = ".cleanzip-"
        private const val END = ".half"
        private const val BETWEEN = '\u0000' // no name of a file can have this

        fun isHalf(name: String) = name.startsWith(START)
    }
}

/** Trip.zip.001, .002 and so on. */
internal fun partOf(
    whole: File,
    number: Int,
) = whole.resolveSibling("${whole.name}.${number.toString().padStart(3, '0')}")
