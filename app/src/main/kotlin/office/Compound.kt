package com.cleanfolder.app.office

import java.io.File
import java.io.IOException
import java.nio.ByteBuffer
import java.nio.ByteOrder

/** The files of an office from before 2007 are a small disk of their own, with streams in it. */
class Compound(
    file: File,
) {
    private val raw: ByteBuffer
    private val big: Int
    private val table: IntArray
    private val small: IntArray
    private val entries: Map<String, Entry>
    private val inner: ByteArray

    private class Entry(
        val start: Int,
        val size: Long,
    )

    init {
        if (file.length() !in SMALL..BIGGEST) throw IOException()
        raw = ByteBuffer.wrap(file.readBytes()).order(ByteOrder.LITTLE_ENDIAN)
        big = 1 shl raw.getShort(30).toInt().also { if (it !in 9..12) throw IOException() }
        table = tables().flatMap(::numbers).toIntArray()
        val folder =
            chain(
                raw.getInt(48),
                table,
            ).fold(ArrayList<ByteArray>()) { all, at -> all.apply { add(sector(at)) } }
        val lines = folder.flatMap { part -> (part.indices step ENTRY).map { part to it } }
        entries =
            lines.mapNotNull { (part, at) -> entryAt(ByteBuffer.wrap(part).order(ByteOrder.LITTLE_ENDIAN), at) }.toMap()
        small = chain(raw.getInt(60), table).flatMap(::numbers).toIntArray()
        inner = entries[ROOT]?.let { read(it, table, ::sector) } ?: ByteArray(0)
    }

    /** Where the big table lies: the first places at the beginning of the file, the others in a chain. */
    private fun tables(): List<Int> {
        val first = (0 until FIRST_PLACES).map { raw.getInt(76 + it * 4) }
        val more =
            generateSequence(raw.getInt(68)) { at -> raw.getInt(placeOf(at) + big - 4) }
                .takeWhile { it >= 0 }
                .take(MOST_TABLES)
                .flatMap { at -> numbers(at).dropLast(1) }
        return (first + more).filter { it >= 0 }
    }

    private fun placeOf(sector: Int): Int {
        val at = (sector + 1L) * big
        if (sector < 0 || at + big > raw.capacity()) throw IOException()
        return at.toInt()
    }

    private fun numbers(sector: Int): List<Int> =
        placeOf(sector).let { at ->
            (0 until big / 4).map {
                raw.getInt(
                    at + it * 4,
                )
            }
        }

    /** The last one of a file is often cut off. */
    private fun sector(number: Int): ByteArray {
        val at = (number + 1L) * big
        if (number < 0 || at >= raw.capacity()) throw IOException()
        return raw.array().copyOfRange(at.toInt(), minOf(at + big, raw.capacity().toLong()).toInt()).copyOf(big)
    }

    private fun chain(
        start: Int,
        table: IntArray,
    ): List<Int> =
        generateSequence(start) { at -> table.getOrNull(at) }.takeWhile { it >= 0 }.take(table.size + 1).toList()

    private fun entryAt(
        part: ByteBuffer,
        at: Int,
    ): Pair<String, Entry>? {
        val length = part.getShort(at + 64).toInt()
        if (part.get(at + 66).toInt() == 0 || length !in 2..64) return null
        val name = String(part.array(), at, length - 2, Charsets.UTF_16LE)
        val isRoot = part.get(at + 66).toInt() == IS_ROOT
        val size = part.getInt(at + 120).toLong() and 0xFFFFFFFFL
        return (if (isRoot) ROOT else name) to Entry(part.getInt(at + 116), size)
    }

    private fun read(
        entry: Entry,
        table: IntArray,
        piece: (Int) -> ByteArray,
    ): ByteArray {
        val size = entry.size.coerceAtMost(raw.capacity().toLong()).toInt()
        val all = ByteArray(size)
        var at = 0 // why: piece after piece
        for (number in chain(entry.start, table)) {
            if (at >= size) break
            val part = piece(number)
            part.copyInto(all, at, 0, minOf(part.size, size - at))
            at += part.size
        }
        return all
    }

    fun has(name: String) = name in entries

    /** Null: there is no stream with this name. */
    fun stream(name: String): ByteBuffer? {
        val entry = entries[name] ?: return null
        val bytes =
            if (entry.size >= SMALL) {
                read(entry, table, ::sector)
            } else {
                read(entry, small) { number ->
                    val at = number * TINY
                    if (number < 0 || at >= inner.size) throw IOException()
                    inner.copyOfRange(at, minOf(at + TINY, inner.size))
                }
            }
        return ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
    }

    companion object {
        val SIGN = byteArrayOf(0xD0.toByte(), 0xCF.toByte(), 0x11, 0xE0.toByte())
        private const val ROOT = "/"
        private const val IS_ROOT = 5
        private const val ENTRY = 128
        private const val TINY = 64
        private const val FIRST_PLACES = 109
        private const val MOST_TABLES = 10_000

        /** Smaller streams lie in pieces of 64 bytes. */
        private const val SMALL = 4_096L
        private const val BIGGEST = 120_000_000L
    }
}
