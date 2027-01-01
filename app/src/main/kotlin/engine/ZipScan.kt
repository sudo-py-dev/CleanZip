package com.cleanfolder.app.engine

import java.io.EOFException
import java.util.zip.DataFormatException

/** One whole file in a ZIP: its own header, its bytes, and all until [end]. */
internal class Piece(
    val start: Long,
    val end: Long,
    val flags: Int,
    val method: Int,
    /** Time and day, as they stand in the header. */
    val moment: Int,
    val sizes: Sizes,
    val name: ByteArray,
    /** What the list at the end of the archive has to repeat. */
    val extra: ByteArray,
)

/** Looks for the files in a ZIP without its list, because the list is what most often is broken. */
internal class ZipScan(
    private val from: ZipReader,
    private val progress: Progress,
) {
    /** So many files begin, but are not whole. */
    var lost = 0 // why: it counts while the pieces are read
        private set

    /** Ends early when it is stopped. */
    fun pieces(): Sequence<Piece> = generateSequence(next(0)) { next(it.end) }

    private fun next(start: Long): Piece? =
        generateSequence(from.find(start, FILE)) { from.find(it + ZipReader.MARK_SIZE, FILE) }
            .onEach { progress.onProgress(it.toFloat() / from.length, 0) }
            .firstNotNullOfOrNull { at -> read(at).also { if (it == null && !progress.isStopped) lost++ } }

    private fun read(start: Long): Piece? =
        try {
            val head = from.bytes(start, HEADER)
            val name = from.bytes(start + HEADER, head.word(26))
            val extra = from.bytes(start + HEADER + name.size, head.word(28))
            val data = start + HEADER + name.size + extra.size
            val flags = head.word(6)
            val method = head.word(8)
            // Who wrote it can have known the size only afterwards. Then it stands behind the bytes
            val (sizes, end) =
                if (flags and BEHIND != 0) behind(data, method, flags) else before(data, method, flags, head, extra)
            Piece(start, end, flags, method, head.int(10), sizes, name, kept(extra)).takeIf { name.isNotEmpty() }
        } catch (_: EOFException) {
            null
        } catch (_: DataFormatException) {
            null
        }

    private fun before(
        data: Long,
        method: Int,
        flags: Int,
        head: ByteArray,
        extra: ByteArray,
    ): Pair<Sizes, Long> {
        val long = fields(extra).find { it.word(0) == LONG }?.takeIf { it.size >= 20 }
        val packed = head.size(18).let { if (it == FULL && long != null) long.longSize(12) else it }
        val size = head.size(22).let { if (it == FULL && long != null) long.longSize(4) else it }
        val said = Sizes(head.int(14), packed, size)
        val end = data + said.packed
        if (end !in data..from.length) throw EOFException()
        val isRight =
            when {
                // Nobody can look into it. But then another header follows, or nothing
                flags and LOCKED != 0 || method !in listOf(STORED, DEFLATED) ->
                    end == from.length || from.bytes(end, 2).word(0) == PK
                method == STORED -> said.packed == said.size && from.crcOf(data, end) == said.crc
                else -> from.unpack(data).let { it.crc == said.crc && it.size == said.size && it.packed == said.packed }
            }
        if (!isRight) throw DataFormatException()
        return said to end
    }

    private fun behind(
        data: Long,
        method: Int,
        flags: Int,
    ): Pair<Sizes, Long> {
        if (method != DEFLATED || flags and LOCKED != 0) return behindMark(data)
        val real = from.unpack(data)
        val at = data + real.packed
        val hasMark = from.bytes(at, ZipReader.MARK_SIZE).int(0) == SIZES
        val tail = if (hasMark) at + ZipReader.MARK_SIZE else at
        if (from.bytes(tail, 4).int(0) != real.crc) throw DataFormatException()
        val isLong = tail + LONG_TAIL <= from.length && from.bytes(tail + 4, 16).longSize(8) == real.size
        val end = tail + if (isLong) LONG_TAIL else SHORT_TAIL
        if (end > from.length) throw EOFException()
        return real to end
    }

    /** Its bytes cannot be read, so the mark behind them has to say how many there were. */
    private fun behindMark(data: Long): Pair<Sizes, Long> =
        generateSequence(from.find(data, SIZES)) { from.find(it + 1, SIZES) }
            .firstNotNullOfOrNull { mark ->
                val tail = from.bytes(mark + ZipReader.MARK_SIZE, SHORT_TAIL)
                val end = mark + ZipReader.MARK_SIZE + SHORT_TAIL
                (Sizes(tail.int(0), tail.size(4), tail.size(8)) to end).takeIf { tail.size(4) == mark - data }
            } ?: throw EOFException()

    /** How it is locked, and its name in all languages. The rest was only for its own header. */
    private fun kept(extra: ByteArray): ByteArray =
        fields(extra).filter { it.word(0) in listOf(AES, UNICODE_NAME) }.fold(ByteArray(0), ByteArray::plus)

    private fun fields(extra: ByteArray): List<ByteArray> =
        generateSequence(0) { at -> at + FIELD + extra.word(at + 2) }
            .takeWhile { it + FIELD <= extra.size && it + FIELD + extra.word(it + 2) <= extra.size }
            .map { extra.copyOfRange(it, it + FIELD + extra.word(it + 2)) }
            .toList()

    private companion object {
        const val FILE = 0x04034B50
        const val SIZES = 0x08074B50
        const val PK = 0x4B50
        const val HEADER = 30
        const val FIELD = 4
        const val SHORT_TAIL = 12
        const val LONG_TAIL = 20
        const val LOCKED = 1
        const val BEHIND = 8
        const val STORED = 0
        const val DEFLATED = 8
        const val LONG = 0x0001
        const val AES = 0x9901
        const val UNICODE_NAME = 0x7075
        const val FULL = 0xFFFFFFFFL
    }
}
