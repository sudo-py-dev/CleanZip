package com.cleanfolder.app.office

import java.io.File
import java.io.IOException
import java.io.InputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipException
import java.util.zip.ZipFile

/** The new files of an office are a ZIP with many small parts. No part comes out bigger than it may be. */
class Parcel(
    file: File,
) : AutoCloseable {
    private val zip =
        try {
            ZipFile(file)
        } catch (problem: ZipException) {
            throw IOException(problem)
        }

    /** The names inside, for who wrote them with other letters. */
    private val byName by lazy {
        zip
            .entries()
            .asSequence()
            .take(MOST)
            .associateBy { it.name.lowercase() }
    }

    private fun find(way: String): ZipEntry? = zip.getEntry(way) ?: byName[way.lowercase()]

    fun has(way: String) = find(way) != null

    fun tree(way: String): Tag? = find(way)?.let { entry -> open(entry, BIGGEST_TEXT).use(Tag::read) }

    fun <T> read(
        way: String,
        how: (InputStream) -> T,
    ): T? = find(way)?.let { entry -> open(entry, BIGGEST_SHEET).use(how) }

    fun bytes(way: String): ByteArray? = find(way)?.let { entry -> open(entry, BIGGEST_PICTURE).use { it.readBytes() } }

    private fun open(
        entry: ZipEntry,
        most: Long,
    ): InputStream = Limited(zip.getInputStream(entry), most)

    /** Where each link of this part leads: its name, and the way inside the file or an address outside. */
    fun links(way: String): Map<String, Link> {
        val folder = way.substringBeforeLast('/', "")
        val tree = tree("$folder/_rels/${way.substringAfterLast('/')}.rels".trimStart('/')) ?: return emptyMap()
        return tree
            .all("Relationship")
            .mapNotNull { tag ->
                val goal = tag["Target"] ?: return@mapNotNull null
                val isOutside = tag["TargetMode"] == "External"
                val kind = tag["Type"].orEmpty().substringAfterLast('/')
                tag["Id"]?.let { it to Link(kind, if (isOutside) goal else wayFrom(folder, goal), isOutside) }
            }.toMap()
    }

    class Link(
        /** image, slide, hyperlink and so on. */
        val kind: String,
        val way: String,
        val isOutside: Boolean,
    )

    override fun close() = zip.close()

    private class Limited(
        private val from: InputStream,
        private val most: Long,
    ) : InputStream() {
        private var count = 0L // why: it counts what came out

        override fun read(): Int = from.read().also { if (it >= 0) passed(1) }

        override fun read(
            into: ByteArray,
            at: Int,
            size: Int,
        ): Int = from.read(into, at, size).also { if (it > 0) passed(it) }

        private fun passed(size: Int) {
            count += size
            if (count > most) throw IOException()
        }

        override fun close() = from.close()
    }

    companion object {
        private const val MOST = 20_000
        private const val BIGGEST_TEXT = 60_000_000L
        private const val BIGGEST_SHEET = 400_000_000L
        private const val BIGGEST_PICTURE = 50_000_000L

        /** ../media/a.png, seen from ppt/slides, is ppt/media/a.png. */
        fun wayFrom(
            folder: String,
            goal: String,
        ): String {
            if (goal.startsWith('/')) return goal.drop(1)
            val way = ArrayList(folder.split('/').filter { it.isNotEmpty() })
            goal.split('/').forEach { part ->
                when (part) {
                    ".." -> way.removeLastOrNull()
                    ".", "" -> Unit
                    else -> way += part
                }
            }
            return way.joinToString("/")
        }
    }
}
