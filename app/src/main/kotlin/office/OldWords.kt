package com.cleanfolder.app.office

import java.nio.ByteBuffer

/**
 * Words in an XLS. They can begin in one record and go on in the next, which then says again if a letter has one byte
 * or two.
 */
internal class OldWords(
    private val parts: List<ByteBuffer>,
    start: Int,
) {
    private var part = 0 // why: it goes from one to the next
    private var at = start // why: the same

    /** Each record has some empty bytes behind it. */
    private val end get() = parts[part].capacity() - SPARE

    private fun byte(): Int {
        if (at >= end && part < parts.lastIndex) {
            part++
            at = 0
        }
        return parts[part].let { if (at < it.capacity()) it.get(at++).toInt() and 0xFF else 0 }
    }

    private fun number() = byte() or (byte() shl 8)

    /** With its length in one byte. */
    fun short(): String = letters(byte(), byte() and WIDE != 0)

    /** With its length in two bytes. */
    fun long(): String = text(number())

    private fun text(length: Int): String {
        val flags = byte()
        val runs = if (flags and RICH != 0) number() else 0
        val more = if (flags and FAR != 0) number() or (number() shl 16) else 0
        val text = letters(length, flags and WIDE != 0)
        skip(runs * 4L + more.coerceAtLeast(0))
        return text
    }

    private fun letters(
        length: Int,
        isWide: Boolean,
    ): String {
        val text = StringBuilder()
        var isWideNow = isWide // why: the next record can say it again
        while (text.length < length) {
            if (at >= end) {
                if (part == parts.lastIndex) break
                part++
                at = 1
                isWideNow = parts[part].get(0).toInt() and WIDE != 0
                continue
            }
            text.append((if (isWideNow) number() else byte()).toChar())
        }
        return text.toString()
    }

    private fun skip(count: Long) {
        var left = count // why: it can go over some records
        while (left > 0) {
            val here = (end - at).coerceAtLeast(0)
            if (left <= here || part == parts.lastIndex) {
                at += minOf(left, here.toLong()).toInt()
                return
            }
            left -= here
            part++
            at = 0
        }
    }

    fun all(count: Int): List<String> =
        generateSequence { if (at >= end && part == parts.lastIndex) null else long() }
            .take(count.coerceIn(0, MOST))
            .toList()

    private companion object {
        const val SPARE = 16
        const val WIDE = 1
        const val FAR = 4
        const val RICH = 8
        const val MOST = 1_000_000
    }
}
