package com.cleanfolder.app.engine

import java.nio.ByteBuffer
import java.nio.CharBuffer
import java.nio.charset.CharacterCodingException
import java.nio.charset.Charset
import java.nio.charset.CharsetEncoder
import java.nio.charset.CodingErrorAction

/** How the letters of a file are written as bytes. [mark] stands before them in some files, and stays there. */
class Letters(
    val charset: Charset,
    private val mark: ByteArray = ByteArray(0),
) {
    /** Null when a sign has no place in these letters. Never a question mark instead of it. */
    fun write(text: String): ByteArray? =
        try {
            val out = strict(charset.newEncoder(), text)
            mark + ByteArray(out.remaining()).also { out.get(it) }
        } catch (_: CharacterCodingException) {
            null
        }

    /** Null when some bytes are no letters. */
    private fun read(bytes: ByteArray): String? =
        try {
            charset
                .newDecoder()
                .onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT)
                .decode(ByteBuffer.wrap(bytes, mark.size, bytes.size - mark.size))
                .toString()
        } catch (_: CharacterCodingException) {
            null
        }

    companion object {
        val usual = Letters(Charsets.UTF_8)

        private val marked =
            listOf(
                Letters(Charsets.UTF_32LE, byteArrayOf(-1, -2, 0, 0)),
                Letters(Charsets.UTF_32BE, byteArrayOf(0, 0, -2, -1)),
                Letters(Charsets.UTF_8, byteArrayOf(-17, -69, -65)),
                Letters(Charsets.UTF_16LE, byteArrayOf(-1, -2)),
                Letters(Charsets.UTF_16BE, byteArrayOf(-2, -1)),
            )

        /** From before Unicode: Hebrew first, then the west of Europe. */
        private val old = listOf("windows-1255", "windows-1252").map { Letters(Charset.forName(it)) }

        /** The text with its letters, or null when it is no text. */
        fun read(bytes: ByteArray): Pair<String, Letters>? {
            val sure = marked.find { bytes.startsWith(it.mark) } ?: wide(bytes)
            val tries = if (sure != null) listOf(sure) else listOf(usual) + old
            return tries.firstNotNullOfOrNull { letters ->
                letters.read(bytes)?.takeIf(::isText)?.let { it to letters }
            }
        }

        /** Two bytes for each letter without a mark: every second byte is nearly always the same small one. */
        private fun wide(bytes: ByteArray): Letters? {
            val count = minOf(bytes.size, SAMPLE) / 2
            if (count < FEWEST) return null
            val small = { at: Int -> (0 until count).count { bytes[it * 2 + at] in 0..SMALL } }
            val (even, odd) = small(0) to small(1)
            return when {
                odd > count * MANY && even < count * FEW -> Letters(Charsets.UTF_16LE)
                even > count * MANY && odd < count * FEW -> Letters(Charsets.UTF_16BE)
                else -> null
            }
        }

        private fun ByteArray.startsWith(mark: ByteArray) =
            size >= mark.size && mark.indices.all { this[it] == mark[it] }

        /** Nothing in it only a machine understands. */
        fun isText(text: String) = text.none { it < ' ' && it !in "\n\r\t\u000C\u001B" }

        private fun strict(
            encoder: CharsetEncoder,
            text: String,
        ) = encoder
            .onMalformedInput(CodingErrorAction.REPORT)
            .onUnmappableCharacter(CodingErrorAction.REPORT)
            .encode(CharBuffer.wrap(text))

        private const val SAMPLE = 512
        private const val FEWEST = 4
        private const val SMALL: Byte = 7
        private const val MANY = 0.75f
        private const val FEW = 0.25f
    }
}
