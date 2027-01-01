package com.cleanfolder.app.engine

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

/** Texts are read as they are, and saved without ever damaging a file. */
class TextsTest {
    @get:Rule val folder = TemporaryFolder()

    private val home by lazy { folder.newFolder("home") }
    private val texts by lazy { Texts(Halves(folder.root.resolve("halves"))) }

    private fun file(
        bytes: ByteArray,
        name: String = "a.txt",
    ): File = home.resolve(name).apply { writeBytes(bytes) }

    @Test
    fun `each kind of letters is read, and stays the same when it is saved`() {
        val kinds =
            mapOf(
                "UTF-8" to byteArrayOf(),
                "UTF-8 " to byteArrayOf(-17, -69, -65),
                "UTF-16LE" to byteArrayOf(-1, -2),
                "UTF-16BE" to byteArrayOf(-2, -1),
                "UTF-32LE" to byteArrayOf(-1, -2, 0, 0),
                "UTF-32BE" to byteArrayOf(0, 0, -2, -1),
                "windows-1255" to byteArrayOf(),
            )
        kinds.forEach { (name, mark) ->
            val charset = charset(name.trim())
            val file = file(mark + "שלום, world\n".toByteArray(charset))
            val paper = texts.read(file)
            assertEquals(name, "שלום, world\n", paper.text)
            texts.write(file, "שלום again\n", paper)
            assertArrayEquals(name, mark + "שלום again\n".toByteArray(charset), file.readBytes())
        }
    }

    @Test
    fun `two bytes for a letter are known without a mark`() {
        listOf(Charsets.UTF_16LE, Charsets.UTF_16BE).forEach { charset ->
            assertEquals("Hello there", texts.read(file("Hello there".toByteArray(charset))).text)
            assertEquals("שלום לכולם", texts.read(file("שלום לכולם".toByteArray(charset))).text)
        }
    }

    @Test
    fun `the line ends of Windows stay`() {
        val file = file("a\r\nb\r\n".toByteArray())
        val paper = texts.read(file)
        assertEquals("a\nb\n", paper.text)
        texts.write(file, "a\nb\nc\n", paper)
        assertEquals("a\r\nb\r\nc\r\n", file.readText())
    }

    @Test
    fun `mixed line ends stay as they are`() {
        val file = file("a\r\nb\nc".toByteArray())
        val paper = texts.read(file)
        texts.write(file, paper.text + "d", paper)
        assertEquals("a\r\nb\ncd", file.readText())
    }

    @Test
    fun `a sign that does not fit is a question, and the file stays`() {
        val old = "שלום".toByteArray(charset("windows-1255"))
        val file = file(old)
        val paper = texts.read(file)
        assertThrows(Problem.OtherLetters::class.java) { texts.write(file, "שלום 😀", paper) }
        assertArrayEquals(old, file.readBytes())
        texts.write(file, "שלום 😀", paper, isWide = true)
        assertEquals("שלום 😀", file.readText())
    }

    @Test
    fun `what another app has changed is not overwritten`() {
        val file = file("one".toByteArray())
        val paper = texts.read(file)
        file.writeText("another")
        assertThrows(Problem.Changed::class.java) { texts.write(file, "mine", paper) }
        assertEquals("another", file.readText())
        texts.write(file, "mine", paper, isForced = true)
        assertEquals("mine", file.readText())
    }

    @Test
    fun `it can be saved again and again, and nothing is left beside it`() {
        val file = file("1".toByteArray())
        val last = (2..5).fold(texts.read(file)) { paper, n -> texts.write(file, "$n", paper) }
        assertEquals("5", last.text)
        assertEquals(listOf("a.txt"), home.list()?.toList())
    }

    @Test
    fun `a copy takes a free name`() {
        val file = file("one".toByteArray())
        val (copy, paper) = texts.writeNew(file, "two", texts.read(file))
        assertEquals("a (2).txt", copy.name)
        assertEquals("two", copy.readText())
        assertEquals("one", file.readText())
        assertEquals(Stamp(copy), paper.stamp)
    }

    @Test
    fun `a folder that cannot be written is told`() {
        val file = file("one".toByteArray())
        val paper = texts.read(file)
        val gone = File(home, "gone/a.txt")
        assertThrows(Problem::class.java) { texts.write(gone, "two", paper, isForced = true) }
        assertFalse(gone.exists())
    }

    @Test
    fun `what only a machine reads is no text, and a huge one is not opened`() {
        assertThrows(Problem.NoText::class.java) { texts.read(file(byteArrayOf(1, 2, 3, 0, 5))) }
        val huge = file(ByteArray(0)).apply { java.io.RandomAccessFile(this, "rw").use { it.setLength(16_000_001) } }
        assertThrows(Problem.TooLong::class.java) { texts.read(huge) }
        assertEquals("", texts.read(file(ByteArray(0))).text)
    }

    @Test
    fun `a very long text, or a very long line, is only read`() {
        assertTrue(texts.read(file("a\n".repeat(Paper.MOST_TO_WRITE / 2).toByteArray())).canWrite)
        assertFalse(texts.read(file("a\n".repeat(Paper.MOST_TO_WRITE).toByteArray())).canWrite)
        assertFalse(texts.read(file("a".repeat(Paper.MOST_IN_LINE + 1).toByteArray())).canWrite)
    }

    @Test
    fun `a draft is there for the same text only, and goes after a month`() {
        val day = 24 * 60 * 60 * 1_000L
        val drafts = Drafts(folder.root.resolve("drafts")) { System.currentTimeMillis() }
        val origin = Origin("/phone/a.txt", Stamp(3, 4))
        drafts.keep(origin, "line 1\nline 2")
        assertEquals("line 1\nline 2", drafts.find(Origin("/phone/a.txt", Stamp(3, 4))))
        assertNull(drafts.find(Origin("/phone/a.txt", Stamp(3, 5))))
        assertNull(drafts.find(Origin("/phone/b.txt", Stamp(3, 4))))
        drafts.clean()
        assertEquals("line 1\nline 2", drafts.find(origin))
        Drafts(folder.root.resolve("drafts")) { System.currentTimeMillis() + 31 * day }.clean()
        assertNull(drafts.find(origin))
        drafts.keep(origin, "again")
        drafts.drop(origin)
        assertNull(drafts.find(origin))
    }
}
