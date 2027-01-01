package com.cleanfolder.app.engine

import net.sf.sevenzipjbinding.ArchiveFormat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class ArchivesTest {
    @get:Rule val folder = TemporaryFolder()
    private val root get() = folder.root
    private val archives by lazy { Archives(root.resolve("inner")) }
    private val hello = "hello".toByteArray()

    private fun namesIn(contents: Contents) = contents.files.map { it.path }

    @Test
    fun `reads what WinRAR made, old and new`() {
        listOf("rar4.rar", "rar5.rar").forEach { name ->
            val contents = archives.open(root.sample(name))
            assertEquals(name, 9, contents.files.size)
            assertEquals(name, 1_690L, contents.size)
            assertTrue(name, namesIn(contents).contains("folder/smallfile1.bin"))
            assertEquals(name, false, contents.isLocked)
        }
    }

    @Test
    fun `an archive that hides its names asks for the password`() {
        listOf("rar4-hidden.rar", "rar5-hidden.rar").forEach { name ->
            val file = root.sample(name)
            assertThrows(name, Problem.NeedsPassword::class.java) { archives.open(file) }
            assertThrows(name, Problem.WrongPassword::class.java) { archives.open(file, "wrong") }
            assertEquals(name, 9, archives.open(file, PASSWORD).files.size)
        }
    }

    @Test
    fun `a locked archive that shows its names says so`() {
        listOf("rar4-locked.rar", "rar5-locked.rar").forEach { name ->
            assertTrue(name, archives.open(root.sample(name)).isLocked)
        }
    }

    @Test
    fun `a split RAR opens, and names a part that is missing`() {
        val parts = (1..5).map { root.sample("split.part00$it.rar") }
        val whole = archives.open(parts.first())
        assertEquals(null, whole.missing)
        assertEquals(parts.sumOf { it.length() }, whole.weight)
        parts[2].delete()
        assertEquals("split.part003.rar", archives.open(parts.first()).missing)
    }

    @Test
    fun `cut parts are one archive again, and name a part that is missing`() {
        val parts =
            root
                .archive(
                    "Trip.7z",
                    ArchiveFormat.SEVEN_ZIP,
                    "a.txt" to ByteArray(9_000) { (it * 7).toByte() },
                ).cut(4)
        assertEquals(listOf("a.txt"), namesIn(archives.open(parts.first())))
        parts[1].delete()
        val problem = assertThrows(Problem.MissingPart::class.java) { archives.open(parts.first()) }
        assertEquals("Trip.7z.002", problem.name)
    }

    @Test
    fun `reads every format that people send`() {
        listOf(
            "a.zip" to ArchiveFormat.ZIP,
            "a.7z" to ArchiveFormat.SEVEN_ZIP,
            "a.tar" to ArchiveFormat.TAR,
        ).forEach { (name, format) ->
            val file = root.archive(name, format, "x/hello.txt" to hello, "y.txt" to hello)
            assertEquals(name, setOf("x/hello.txt", "y.txt"), namesIn(archives.open(file)).toSet())
        }
        listOf(
            "b.txt.gz" to ArchiveFormat.GZIP,
            "b.txt.bz2" to ArchiveFormat.BZIP2,
            "b.txt.xz" to ArchiveFormat.XZ,
        ).forEach { (name, format) ->
            assertEquals(name, 1, archives.open(root.archive(name, format, "b.txt" to hello)).files.size)
        }
    }

    /** The packages of Linux, written here by hand as their makers describe them. */
    @Test
    fun `opens a DEB, a CPIO and an RPM`() {
        fun part(
            name: String,
            size: Int,
        ) = listOf(name to 16, "0" to 12, "0" to 6, "0" to 6, "100644" to 8, "$size" to 10)
            .joinToString("", postfix = "`\n") { (word, wide) -> word.padEnd(wide) }
        val deb = root.resolve("a.deb")
        deb.writeText("!<arch>\n${part("debian-binary", 4)}2.0\n${part("data.tar", 6)}123456")
        assertEquals(listOf("data.tar"), namesIn(archives.open(deb)))

        fun piece(
            name: String,
            data: String,
        ): String {
            val numbers = listOf(1, 0x81A4, 0, 0, 1, 0, data.length, 0, 0, 0, 0, name.length + 1, 0)
            val head = "070701" + numbers.joinToString("") { "%08X".format(it) } + name + "\u0000"
            return head.padEnd((head.length + 3) / 4 * 4, '\u0000') + data.padEnd((data.length + 3) / 4 * 4, '\u0000')
        }
        val cpio = root.resolve("a.cpio")
        cpio.writeText(piece("hello.txt", "hello") + piece("TRAILER!!!", ""))
        assertEquals(listOf("hello.txt"), namesIn(archives.open(cpio)))

        val lead = byteArrayOf(0xED.toByte(), 0xAB.toByte(), 0xEE.toByte(), 0xDB.toByte(), 3, 0) + ByteArray(90)
        lead[79] = 5
        val head = byteArrayOf(0x8E.toByte(), 0xAD.toByte(), 0xE8.toByte(), 1) + ByteArray(12)
        val rpm = root.resolve("a.rpm")
        rpm.writeBytes(lead + head + head + cpio.readBytes())
        assertEquals(1, archives.open(rpm).files.size)
    }

    @Test
    fun `a TAR inside a GZIP shows its files, not the TAR`() {
        val file = root.gzip(root.archive("Trip.tar", ArchiveFormat.TAR, "a.txt" to hello, "b/c.txt" to hello))
        val contents = archives.open(file)
        assertEquals(listOf("a.txt", "b/c.txt"), namesIn(contents))
        assertEquals(1, root.resolve("inner").list()?.size)
        archives.forget(file)
        assertEquals(0, root.resolve("inner").list()?.size)
    }

    @Test
    fun `cleaning at the start takes only what an earlier start left, never an archive that opens already`() {
        val old = root.resolve("inner/old.tar").apply { parentFile?.mkdirs() }.apply { writeText("old") }
        val file = root.gzip(root.archive("Trip.tar", ArchiveFormat.TAR, "a.txt" to hello))
        val contents = archives.open(file)
        assertFalse(old.exists())
        archives.forgetAll()
        assertEquals(1, root.resolve("inner").list()?.size)
        assertEquals(1, contents.files.size)
    }

    @Test
    fun `broken, empty and other files are unreadable`() {
        val broken = root.sample("rar5.rar").apply { writeBytes(readBytes().copyOf(60)) }
        val empty = root.resolve("empty.zip").apply { createNewFile() }
        val text = root.resolve("text.zip").apply { writeText("this is no archive at all") }
        val gone = root.resolve("gone.zip")
        listOf(empty, text, gone).forEach {
            assertThrows(it.name, Problem.Unreadable::class.java) { archives.open(it) }
        }
        val left = runCatching { archives.open(broken) }
        assertTrue(left.getOrNull()?.files.isNullOrEmpty())
    }
}
