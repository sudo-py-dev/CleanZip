package com.cleanfolder.app.files

import com.cleanfolder.app.engine.hasNext
import java.io.DataInputStream
import java.io.File
import java.io.IOException

/** The same content more than once, byte by byte. The oldest is the first. */
data class Twins(
    val items: List<Item>,
) {
    /** What is freed when only one of them stays. */
    val waste get() = (items.size - 1) * (items.first().amount ?: 0)
}

/** Those among [alike] that are really the same, the most waste first. Null when it was stopped. */
fun twinsOf(
    alike: List<List<Item>>,
    isStopped: () -> Boolean,
    onStep: (Float) -> Unit = {},
): List<Twins>? {
    val all = alike.sumOf { Twins(it).waste }.coerceAtLeast(1)
    var done = 0L // why: it is the way through all files
    val found = ArrayList<Twins>()
    alike.forEach { group ->
        val kinds = ArrayList<MutableList<Item>>()
        group.sortedWith(compareBy({ it.time }, { it.file.path })).forEach { item ->
            val same = kinds.firstOrNull { isSame(it.first().file, item.file, isStopped) }
            if (isStopped()) return null
            if (same != null) same += item else kinds += mutableListOf(item)
        }
        found += kinds.filter { it.size > 1 }.map(::Twins)
        done += Twins(group).waste
        onStep(done.toFloat() / all)
    }
    return found.sortedByDescending { it.waste }
}

/** Ends at the first byte that is another one. A file that cannot be read is like no other. */
internal fun isSame(
    one: File,
    other: File,
    isStopped: () -> Boolean,
): Boolean =
    try {
        one.inputStream().use { input ->
            DataInputStream(other.inputStream().buffered(BLOCK)).use { copy ->
                val data = ByteArray(BLOCK)
                val isLike =
                    generateSequence { if (isStopped()) -1 else input.read(data) }
                        .takeWhile { it >= 0 }
                        .all { copy.hasNext(if (it == BLOCK) data else data.copyOf(it)) }
                isLike && !isStopped() && copy.read() < 0
            }
        }
    } catch (_: IOException) {
        false
    }

private const val BLOCK = 1 shl 16
