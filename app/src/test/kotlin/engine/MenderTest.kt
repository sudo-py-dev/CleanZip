package com.cleanfolder.app.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.io.RandomAccessFile
import java.util.zip.ZipFile
import kotlin.random.Random

class MenderTest {
    @get:Rule val folder = TemporaryFolder()
    private val bench by lazy { Bench(folder.root) }
    private val target by lazy { bench.phone.resolve("fixed.zip") }

    private fun mend(
        file: File,
        run: Run = Run(),
    ) = Mender(bench.halves).mend(file, target, run)

    private fun File.cutTo(length: Long) = RandomAccessFile(this, "rw").use { it.setLength(length) }

    /** Where the list begins, as the last bytes say. */
    private fun File.listAt(): Long = readBytes().run { size(size - 6) }

    @Test
    fun `without its list all files are there again, stored, deflated and locked`() {
        Level.entries.flatMap { level -> listOf(null, "secret").map { level to it } }.forEach { (level, password) ->
            val file = bench.make(Format.ZIP, password, level = level)
            val before = bench.inside(file, password)
            file.cutTo(file.listAt())
            val mended = checkNotNull(mend(file))
            assertEquals("$level $password", before, bench.inside(mended.file, password))
            assertEquals(0, mended.lost)
            if (password == null) {
                val names = bench.archives.open(mended.file).entries
                assertEquals(names.size, ZipFile(mended.file).use { it.size() })
            }
            file.delete()
            mended.file.delete()
        }
        bench.nothingIsHalf()
    }

    @Test
    fun `an archive whose sizes stand behind the files, as many apps write it`() {
        val files = List(30) { "f/$it.bin" to Random(it).nextBytes(it * 999) + ByteArray(it * 500) }
        val file = bench.phone.zip("a.zip", *files.toTypedArray())
        file.cutTo(file.listAt() + 50)
        assertEquals(
            files.associate { (name, data) ->
                name to data.toList()
            },
            bench.inside(checkNotNull(mend(file)).file),
        )
    }

    @Test
    fun `one broken file and a cut end lose only these, and the number is told`() {
        val files = List(9) { "$it.bin" to Random(it).nextBytes(20_000) }
        val file = bench.phone.zip("a.zip", *files.toTypedArray())
        file.damage(50_000)
        file.cutTo(file.listAt() - 5_000)
        val mended = checkNotNull(mend(file))
        assertEquals(2, mended.lost)
        assertEquals(7, mended.files)
        assertEquals(
            files
                .filterNot {
                    it.first in listOf("2.bin", "8.bin")
                }.map { it.first }
                .toSet(),
            bench.inside(mended.file).keys,
        )
    }

    @Test
    fun `an archive in the archive is one file, and stays one`() {
        val inner = folder.root.zip("inner.zip", "x.txt" to ByteArray(100), "y.txt" to ByteArray(100))
        folder.root.resolve("Box").mkdir()
        inner.copyTo(folder.root.resolve("Box/inner.zip"))
        val file = bench.phone.resolve("b.zip")
        bench.compressor.compress(Recipe(listOf(folder.root.resolve("Box")), file, Format.ZIP, Level.NONE), Run())
        file.cutTo(file.listAt())
        assertEquals(mapOf("Box/inner.zip" to inner.readBytes().toList()), bench.inside(checkNotNull(mend(file)).file))
    }

    @Test
    fun `rubbish, an empty file and Stop make nothing, and an old file is never replaced`() {
        val rubbish = bench.phone.resolve("x.zip").apply { writeBytes(Random(1).nextBytes(300_000)) }
        assertThrows(Problem.Unreadable::class.java) { mend(rubbish) }
        rubbish.writeText("")
        assertThrows(Problem.Unreadable::class.java) { mend(rubbish) }
        rubbish.delete()
        val file = bench.phone.zip("a.zip", "a" to Random(1).nextBytes(900_000), "b" to Random(2).nextBytes(900_000))
        assertNull(mend(file, Run(stopAt = 0.4f)))
        assertEquals(listOf("a.zip"), bench.phone.list()?.asList())
        target.writeText("mine")
        assertEquals("fixed (2).zip", mend(file)?.file?.name)
        assertEquals("mine", target.readText())
    }

    @Test
    fun `broken at any place it never ends the app, and what it makes can be opened`() {
        val source =
            bench.phone
                .zip(
                    "a.zip",
                    *Array(6) { "$it.txt" to "sea $it ".repeat(300).toByteArray() },
                ).readBytes()
        val file = bench.phone.resolve("b.zip")
        val random = Random(7)
        repeat(200) {
            val bytes = source.copyOf(random.nextInt(source.size))
            repeat(random.nextInt(6)) {
                if (bytes.isNotEmpty()) {
                    bytes[random.nextInt(bytes.size)] =
                        random.nextInt().toByte()
                }
            }
            file.writeBytes(bytes)
            try {
                val made = checkNotNull(mend(file)).file
                assertTrue(
                    bench.archives
                        .open(made)
                        .files
                        .isNotEmpty(),
                )
                made.delete()
            } catch (_: Problem.Unreadable) {
                assertTrue(!target.exists())
            }
        }
        bench.nothingIsHalf()
    }

    @Test
    fun `numbers that are too big for a ZIP go into longer ones`() {
        val big = 5_000_000_000L
        val piece = Piece(0, big, 0, 8, 0, Sizes(1, big, big + 1), "a".toByteArray(), ByteArray(0))
        val line = ZipList.line(piece, big + 2)
        assertEquals(listOf(-1, -1, -1), listOf(20, 24, 42).map(line::int))
        assertEquals(listOf(big + 1, big, big + 2), listOf(51, 59, 67).map(line::longSize))
        assertEquals(98, ZipList.end(70_000, 1, big).size)
        assertEquals(70_000L, ZipList.end(70_000, 1, big).longSize(24))
        assertEquals(22, ZipList.end(7, 1, 100).size)
    }
}
