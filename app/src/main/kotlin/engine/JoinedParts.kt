package com.cleanfolder.app.engine

import net.sf.sevenzipjbinding.IInStream
import net.sf.sevenzipjbinding.ISeekableStream
import java.io.File
import java.io.RandomAccessFile

/** Trip.7z.001, .002 and so on are one file that was cut. This reads them as one again. */
internal class JoinedParts(
    private val parts: List<RandomAccessFile>,
) : IInStream {
    private val starts = parts.runningFold(0L) { sum, part -> sum + part.length() }
    private var at = 0L // why: the engine moves it, as in every file

    override fun seek(
        offset: Long,
        from: Int,
    ): Long {
        at =
            when (from) {
                ISeekableStream.SEEK_SET -> offset
                ISeekableStream.SEEK_CUR -> at + offset
                else -> starts.last() + offset
            }
        return at
    }

    override fun read(data: ByteArray): Int {
        val number = parts.indices.firstOrNull { at < starts[it + 1] } ?: return 0
        parts[number].seek(at - starts[number])
        val count = parts[number].read(data).coerceAtLeast(0)
        at += count
        return count
    }

    override fun close() = Unit // the one who opened them closes them

    companion object {
        /** Null when [first] is not the first of cut parts. */
        fun of(
            first: File,
            open: (File) -> RandomAccessFile,
        ): JoinedParts? {
            if (!first.name.endsWith(".001")) return null
            val there = generateSequence(1) { it + 1 }.map { part(first, it) }.takeWhile { it.isFile }.toList()
            gapAfter(first, there.size)?.let { throw Problem.MissingPart(it) }
            return JoinedParts(there.map(open))
        }

        private fun part(
            first: File,
            number: Int,
        ) = first.resolveSibling(first.name.dropLast(3) + number.toString().padStart(3, '0'))

        /** A later part is there, so this one was forgotten. That the very last one is gone cannot be seen here. */
        private fun gapAfter(
            first: File,
            count: Int,
        ): String? {
            val later = (count + 2..count + LOOK_AHEAD).any { part(first, it).isFile }
            return if (later) part(first, count + 1).name else null
        }

        private const val LOOK_AHEAD = 20
    }
}
