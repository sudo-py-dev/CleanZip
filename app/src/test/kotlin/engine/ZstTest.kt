package com.cleanfolder.app.engine

import net.sf.sevenzipjbinding.ArchiveFormat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

/** Nothing here can make ZST, so one is from the real tool, and the others are put together by hand. */
class ZstTest {
    @get:Rule val folder = TemporaryFolder()
    private val bench by lazy { Bench(folder.root) }

    /** 40 times the same sentence, by zstd 1.5 with its strongest level and a checksum. */
    private val real =
        "28b52ffd647002ed0000b048656c6c6f2066726f6d205a7374616e646172642e200100ae66359b2cffb491"
            .chunked(2)
            .map { it.toInt(16).toByte() }
            .toByteArray()

    private fun file(
        name: String,
        data: ByteArray,
    ) = folder.root.resolve(name).apply { writeBytes(data) }

    /** Pieces of at most 128 KB. [isRepeated]: each is only one byte and how often it comes. */
    private fun zst(
        pieces: List<ByteArray>,
        isRepeated: Boolean = false,
    ) = byteArrayOf(0x28, 0xB5.toByte(), 0x2F, 0xFD.toByte(), 0, 0x58) +
        pieces
            .flatMapIndexed { at, piece ->
                val last = if (at == pieces.lastIndex) 1 else 0
                val head = last or (if (isRepeated) 2 else 0) or ((if (isRepeated) PIECE else piece.size) shl 3)
                listOf(head, head shr 8, head shr 16).map { it.toByte() } + piece.asList()
            }.toByteArray()

    private fun zst(from: File) =
        zst(
            from
                .readBytes()
                .asList()
                .chunked(PIECE)
                .map { it.toByteArray() },
        )

    @Test
    fun `a ZST opens under the name inside, and comes out whole`() {
        val file = file("Notes.txt.zst", real)
        assertEquals(
            listOf("Notes.txt"),
            bench.archives
                .open(file)
                .files
                .map { it.path },
        )
        val text =
            bench
                .inside(file)
                .values
                .single()
                .toByteArray()
                .decodeToString()
        assertEquals("Hello from Zstandard. ".repeat(40), text)
        assertEquals("ZSTD", bench.archives.facts(bench.archives.open(file), null).format)
    }

    @Test
    fun `a TAR in a ZST shows its files, not the TAR`() {
        val data = ByteArray(300_000) { (it * it).toByte() }
        val tar = folder.root.archive("a.tar", ArchiveFormat.TAR, "a.txt" to real, "b/c.bin" to data)
        listOf("Trip.tar.zst", "Trip.tzst").forEach { name ->
            assertEquals(
                mapOf("a.txt" to real.asList(), "b/c.bin" to data.asList()),
                bench.inside(file(name, zst(tar))),
            )
        }
    }

    @Test
    fun `a broken ZST says so`() {
        val broken = file("a.txt.zst", real.copyOf().also { it[it.lastIndex] = 0 })
        val contents = bench.archives.open(broken)
        assertEquals(1, Tester(bench.archives).test(contents, null, Run())?.broken?.size)
        assertThrows(Problem.Unreadable::class.java) { bench.archives.open(file("b.tar.zst", real.copyOf(20))) }
    }

    @Test
    fun `a tiny ZST that becomes huge is stopped`() {
        val archives = Archives(folder.root.resolve("small"), freely = 10_000_000)
        val bomb = zst(List(1_000) { byteArrayOf(0) }, isRepeated = true)
        assertTrue(bomb.size < 5_000)
        assertThrows(Problem.TooHuge::class.java) { archives.open(file("bomb.tar.zst", bomb)) }
        val contents = archives.open(file("bomb.bin.zst", bomb))
        val order = Order(contents, contents.entries, folder.root.resolve("to"), null)
        assertThrows(Problem.TooHuge::class.java) { Extractor(archives, bench.halves).extract(order, Run()) }
    }

    private companion object {
        const val PIECE = 128 * 1024
    }
}
