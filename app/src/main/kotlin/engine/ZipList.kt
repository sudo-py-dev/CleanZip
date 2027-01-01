package com.cleanfolder.app.engine

import java.nio.ByteBuffer
import java.nio.ByteOrder

/** Writes the list that stands at the end of a ZIP. Numbers that are too big for their place go into longer ones. */
internal object ZipList {
    private const val FULL = 0xFFFFFFFFL
    private const val MOST_FILES = 0xFFFFL
    private const val OLD = 20
    private const val LONG = 45
    private const val FOLDER = 0x10

    /** One file, whose own header stands [at] this place. */
    fun line(
        piece: Piece,
        at: Long,
    ): ByteArray {
        val sizes = piece.sizes
        val numbers = listOf(sizes.size, sizes.packed, at)
        val long = numbers.filter { it >= FULL }
        val more = if (long.isEmpty()) 0 else 4 + long.size * 8
        return bytes(46 + piece.name.size + more + piece.extra.size) {
            putInt(0x02014B50)
            putShort(LONG.toShort())
            putShort((if (long.isEmpty()) OLD else LONG).toShort())
            putShort(piece.flags.toShort())
            putShort(piece.method.toShort())
            putInt(piece.moment)
            putInt(sizes.crc)
            putInt(sizes.packed.short())
            putInt(sizes.size.short())
            putShort(piece.name.size.toShort())
            putShort((more + piece.extra.size).toShort())
            putShort(0) // no comment
            putShort(0)
            putShort(0)
            putInt(if (piece.name.last() == '/'.code.toByte()) FOLDER else 0)
            putInt(at.short())
            put(piece.name)
            if (long.isNotEmpty()) {
                putShort(1)
                putShort((long.size * 8).toShort())
                long.forEach(::putLong)
            }
            put(piece.extra)
        }
    }

    /** What stands behind the list: how many [files], and that the list begins [at] this place. */
    fun end(
        files: Long,
        size: Long,
        at: Long,
    ): ByteArray {
        val isLong = files >= MOST_FILES || size >= FULL || at >= FULL
        return (if (isLong) longEnd(files, size, at) else ByteArray(0)) +
            bytes(22) {
                putInt(0x06054B50)
                putInt(0) // one single file, no parts
                putShort(minOf(files, MOST_FILES).toShort())
                putShort(minOf(files, MOST_FILES).toShort())
                putInt(size.short())
                putInt(at.short())
                putShort(0)
            }
    }

    private fun longEnd(
        files: Long,
        size: Long,
        at: Long,
    ) = bytes(56 + 20) {
        putInt(0x06064B50)
        putLong(44)
        putShort(LONG.toShort())
        putShort(LONG.toShort())
        putInt(0)
        putInt(0)
        putLong(files)
        putLong(files)
        putLong(size)
        putLong(at)
        // Where that is
        putInt(0x07064B50)
        putInt(0)
        putLong(at + size)
        putInt(1)
    }

    private fun Long.short() = minOf(this, FULL).toInt()

    private fun bytes(
        size: Int,
        fill: ByteBuffer.() -> Unit,
    ) = ByteBuffer
        .allocate(size)
        .order(ByteOrder.LITTLE_ENDIAN)
        .apply(fill)
        .array()
}
