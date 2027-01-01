package com.cleanfolder.app.engine

import java.io.EOFException
import java.io.File
import java.io.RandomAccessFile
import java.util.zip.CRC32
import java.util.zip.DataFormatException
import java.util.zip.Inflater

/** What the header of a file in a ZIP says about its bytes. */
internal class Sizes(
    val crc: Int,
    val packed: Long,
    val size: Long,
)

/** The bytes of a ZIP that may be broken anywhere. Asking for more than there is throws an [EOFException]. */
internal class ZipReader(
    file: File,
    private val progress: Progress,
) : AutoCloseable {
    private val from = RandomAccessFile(file, "r")
    val length = from.length()

    /** The next place of [mark], or null when there is none or it was stopped. */
    fun find(
        start: Long,
        mark: Int,
    ): Long? {
        val some = ByteArray(STEP)
        // Each step begins a little earlier than the last one ended, because a mark can lie on the edge
        return generateSequence(start) { it + STEP - MARK_SIZE + 1 }
            .takeWhile { it + MARK_SIZE <= length && !progress.isStopped }
            .firstNotNullOfOrNull { at ->
                val count = readAt(at, some)
                (0..count - MARK_SIZE).firstOrNull { some[it] == PK && some.int(it) == mark }?.let { at + it }
            }
    }

    fun bytes(
        at: Long,
        count: Int,
    ): ByteArray {
        if (at < 0 || at + count > length) throw EOFException()
        from.seek(at)
        return ByteArray(count).also(from::readFully)
    }

    /** Fills [some], or as much of it as there is. */
    private fun readAt(
        at: Long,
        some: ByteArray,
    ): Int {
        val count = minOf(some.size.toLong(), length - at).toInt()
        if (count <= 0) return 0
        from.seek(at)
        from.readFully(some, 0, count)
        return count
    }

    /** Gives all bytes from [start] to [end], piece by piece. */
    fun each(
        start: Long,
        end: Long,
        use: (some: ByteArray, count: Int) -> Unit,
    ) {
        val some = ByteArray(STEP)
        generateSequence(start) { it + STEP }.takeWhile { it < end }.forEach { at ->
            if (progress.isStopped) throw EOFException()
            use(some, minOf(readAt(at, some).toLong(), end - at).toInt())
        }
    }

    fun crcOf(
        start: Long,
        end: Long,
    ): Int = CRC32().also { crc -> each(start, end) { some, count -> crc.update(some, 0, count) } }.value.toInt()

    /** Reads to the end of what was compressed, and counts. Throws a [DataFormatException] when it is broken. */
    fun unpack(start: Long): Sizes {
        val inflater = Inflater(true)
        try {
            val crc = CRC32()
            val some = ByteArray(STEP)
            val out = ByteArray(STEP)
            while (!inflater.finished()) {
                if (progress.isStopped) throw EOFException()
                if (inflater.needsInput()) {
                    val count = readAt(start + inflater.bytesRead, some)
                    if (count == 0) throw EOFException()
                    inflater.setInput(some, 0, count)
                }
                if (inflater.needsDictionary()) throw DataFormatException()
                crc.update(out, 0, inflater.inflate(out))
            }
            return Sizes(crc.value.toInt(), inflater.bytesRead, inflater.bytesWritten)
        } finally {
            inflater.end()
        }
    }

    override fun close() = from.close()

    companion object {
        const val MARK_SIZE = 4
        private const val STEP = 64 * 1024
        private const val PK = 'P'.code.toByte()
    }
}

/** In a ZIP the small end of a number comes first. */
internal fun ByteArray.int(at: Int): Int = word(at) or (word(at + 2) shl 16)

internal fun ByteArray.word(at: Int): Int = (this[at].toInt() and 0xFF) or ((this[at + 1].toInt() and 0xFF) shl 8)

/** Four bytes, as a number that is never below zero. */
internal fun ByteArray.size(at: Int): Long = int(at).toLong() and 0xFFFFFFFFL

internal fun ByteArray.longSize(at: Int): Long = size(at) or (size(at + 4) shl 32)
