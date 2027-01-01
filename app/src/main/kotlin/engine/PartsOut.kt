package com.cleanfolder.app.engine

import net.sf.sevenzipjbinding.IOutStream
import net.sf.sevenzipjbinding.ISeekableStream
import java.io.Closeable
import java.io.File
import java.io.IOException
import java.io.RandomAccessFile

/**
 * The engine writes one long file, and this cuts it into parts of [partSize] bytes while it is written. Now and then the
 * engine goes back to change some bytes, also in a part that was full. Without [partSize] it stays one file.
 */
internal class PartsOut(
    private val whole: File,
    private val partSize: Long?,
    private val onError: (at: Long) -> Nothing,
) : IOutStream,
    Closeable {
    // why: as in every file that is written, the next bytes go where the last ones ended
    private var at = 0L
    private var length = 0L
    private var now: Pair<Int, RandomAccessFile>? = null

    /** All that were written. Only one is open at a time, because there can be thousands. */
    val files: List<File>
        get() {
            if (partSize == null) return listOf(whole)
            return (1..partAt(maxOf(length - 1, 0))).map { partOf(whole, it) }
        }

    private fun partAt(place: Long) = if (partSize == null) 1 else (place / partSize).toInt() + 1

    private fun open(number: Int): RandomAccessFile {
        now?.let { (open, file) -> if (open == number) return file }
        close()
        val file = RandomAccessFile(if (partSize == null) whole else partOf(whole, number), "rw")
        now = number to file
        return file
    }

    override fun write(data: ByteArray): Int {
        try {
            // All of it, over the edge of a part too: some parts of the engine do not ask how much was taken
            var done = 0 // why: it counts what is written
            while (done < data.size) done += put(data, done)
            return data.size
        } catch (_: IOException) {
            onError(at)
        }
    }

    /** As much as fits into this part. */
    private fun put(
        data: ByteArray,
        from: Int,
    ): Int {
        val start = at % (partSize ?: Long.MAX_VALUE)
        val count = minOf((data.size - from).toLong(), (partSize ?: Long.MAX_VALUE) - start).toInt()
        val file = open(partAt(at))
        file.seek(start)
        file.write(data, from, count)
        at += count
        length = maxOf(length, at)
        return count
    }

    override fun seek(
        offset: Long,
        from: Int,
    ): Long {
        at =
            when (from) {
                ISeekableStream.SEEK_SET -> offset
                ISeekableStream.SEEK_CUR -> at + offset
                else -> length + offset
            }
        return at
    }

    override fun setSize(size: Long) {
        val before = files
        length = size
        val after = files
        (before - after.toSet()).forEach { it.delete() }
        open(partAt(maxOf(size - 1, 0))).setLength(size - (after.size - 1) * (partSize ?: 0))
    }

    /** On the storage for real, and not only on the way to it. */
    override fun close() {
        now?.second?.use { it.fd.sync() }
        now = null
    }
}
