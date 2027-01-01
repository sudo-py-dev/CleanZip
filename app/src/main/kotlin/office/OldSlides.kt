package com.cleanfolder.app.office

import java.io.IOException
import java.nio.ByteBuffer

/** Reads the words on the slides of a PPT. Where they stand is not read. */
internal class OldSlides(
    private val file: Compound,
) {
    private class Record(
        val type: Int,
        val kind: Int,
        val at: Int,
        val size: Int,
    )

    /** The words of each slide. The first ones are its title. */
    fun read(): List<List<String>> {
        if (file.has("EncryptedSummary")) throw OfficeLocked()
        val raw = file.stream("PowerPoint Document") ?: throw IOException()
        val document = records(raw, 0, raw.capacity()).lastOrNull { it.type == DOCUMENT } ?: throw IOException()
        val list = records(raw, document.at, document.size).filter { it.type == LIST && it.kind == SLIDES }
        val outline = list.flatMap { slidesIn(raw, it) }.toList()
        // Newer ones keep the words of a box only beside the box itself
        val onSlides = records(raw, 0, raw.capacity()).filter { it.type == SLIDE }.map { wordsIn(raw, it) }.toList()
        return List(maxOf(outline.size, onSlides.size)) { at ->
            (outline.getOrNull(at).orEmpty() + onSlides.getOrNull(at).orEmpty()).distinct().filter { it.isNotBlank() }
        }
    }

    private fun slidesIn(
        raw: ByteBuffer,
        list: Record,
    ): List<List<String>> =
        records(raw, list.at, list.size).fold(ArrayList<List<String>>()) { all, record ->
            if (record.type == PLACE) all.add(emptyList())
            val words = textOf(raw, record)
            if (words != null && all.isNotEmpty()) all[all.lastIndex] = all.last() + words
            all
        }

    private fun wordsIn(
        raw: ByteBuffer,
        place: Record,
        depth: Int = 0,
    ): List<String> =
        records(raw, place.at, place.size)
            .flatMap { record ->
                val words = textOf(raw, record)
                when {
                    words != null -> listOf(words)
                    record.isFolder && depth < DEEPEST -> wordsIn(raw, record, depth + 1)
                    else -> emptyList()
                }
            }.toList()

    private val Record.isFolder get() = kind and 0xF == 0xF || type == DRAWING

    private fun textOf(
        raw: ByteBuffer,
        record: Record,
    ): String? =
        when (record.type) {
            WIDE -> String(raw.array(), record.at, record.size, Charsets.UTF_16LE)
            NARROW -> String(raw.array(), record.at, record.size, Charsets.ISO_8859_1)
            else -> null
        }?.replace('\r', '\n')?.replace('\u000B', '\n')

    private fun records(
        raw: ByteBuffer,
        from: Int,
        size: Int,
    ): Sequence<Record> {
        val end = from + size
        return generateSequence(recordAt(raw, from, end)) { recordAt(raw, it.at + it.size, end) }
    }

    private fun recordAt(
        raw: ByteBuffer,
        at: Int,
        end: Int,
    ): Record? {
        if (at + HEAD > end) return null
        val size = raw.getInt(at + 4)
        if (size < 0 || size > end - at - HEAD) return null
        val first = raw.getShort(at).toInt() and 0xFFFF
        val type = raw.getShort(at + 2).toInt() and 0xFFFF
        // A folder says so in its lower half, a list what it is for in the upper one
        val kind = if (type == LIST) first shr 4 else first
        return Record(type, kind, at + HEAD, size)
    }

    private companion object {
        const val HEAD = 8
        const val DEEPEST = 20
        const val SLIDES = 0
        const val DOCUMENT = 1_000
        const val SLIDE = 1_006
        const val PLACE = 1_011
        const val DRAWING = 1_036
        const val WIDE = 4_000
        const val NARROW = 4_008
        const val LIST = 4_080
    }
}
