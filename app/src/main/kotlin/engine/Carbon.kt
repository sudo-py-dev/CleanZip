package com.cleanfolder.app.engine

import java.io.DataInputStream
import java.io.File
import java.io.FileOutputStream
import java.io.IOException

/** Writes one file a second time, and tells how far all of them are. */
internal class Carbon(
    private val isMove: Boolean,
    weight: Long,
    private val watcher: Watcher,
) {
    /** What leaves its old place is read twice: to copy it, and to compare it. */
    private val all = weight * if (isMove) 2 else 1

    // why: they count while the bytes go
    private var read = 0L
    var files = 0

    /** False when [file] cannot be read to its end, or at Stop. */
    fun write(
        file: File,
        half: File,
    ): Boolean {
        val out =
            try {
                FileOutputStream(half)
            } catch (_: IOException) {
                throw writeProblem(half, file.length(), 0)
            }
        return out.use {
            pour(file) { data, count ->
                try {
                    out.write(data, 0, count)
                } catch (_: IOException) {
                    throw writeProblem(half, file.length(), half.length())
                }
            }.also { if (isMove) out.fd.sync() } // or it is only in the memory when the old one goes
        }
    }

    fun isSame(
        file: File,
        half: File,
    ) = DataInputStream(half.inputStream().buffered(BLOCK)).use { copy ->
        var isSame = true // why: it is found out piece by piece
        val isRead = pour(file) { data, count -> isSame = isSame && copy.hasNext(data.copyOf(count)) }
        isRead && isSame
    }

    private fun pour(
        file: File,
        onData: (ByteArray, Int) -> Unit,
    ): Boolean =
        try {
            file.inputStream().use { input ->
                val data = ByteArray(BLOCK)
                generateSequence { if (watcher.isStopped) -1 else input.read(data) }
                    .takeWhile { it >= 0 }
                    .forEach { count ->
                        onData(data, count)
                        read += count
                        if (all > 0) watcher.onProgress((read.toFloat() / all).coerceAtMost(1f), files)
                    }
            }
            !watcher.isStopped
        } catch (_: IOException) {
            false
        }

    private companion object {
        const val BLOCK = 1 shl 18
    }
}
