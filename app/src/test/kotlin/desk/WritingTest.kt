package com.cleanfolder.app.desk

import com.cleanfolder.app.engine.Archives
import com.cleanfolder.app.write.Span
import com.cleanfolder.app.write.tick
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream

/** A text from the touch to the file on the phone or in the archive. */
class WritingTest : OnDesk() {
    private val writing get() = desk.writing
    private val written get() = writing.state.value

    private fun wait(test: (Written?) -> Boolean) = runBlocking { withTimeout(20_000) { writing.state.first(test) } }

    private fun text(
        name: String = "a.txt",
        text: String = "one",
    ) = download.resolve(name).apply { writeText(text) }

    private fun begin(file: File): Written {
        writing.open(file)
        return checkNotNull(wait { it?.file == file })
    }

    private fun type(word: String) {
        written?.script?.run { typed(length, 0, word, Span(length + word.length)) }
        writing.touched()
    }

    private fun zip(name: String = "Trip.zip") =
        download.resolve(name).apply {
            ZipOutputStream(outputStream()).use { out ->
                listOf("Trip/a.txt" to "one", "Trip/b.txt" to "stays").forEach { (way, text) ->
                    out.putNextEntry(ZipEntry(way))
                    out.write(text.toByteArray())
                }
            }
        }

    private fun beginInside(archive: File) {
        open(archive)
        val inside =
            checkNotNull(
                desk.state.value.opened
                    ?.inside,
            )
        val node =
            inside.root.children
                .single()
                .children
                .first { it.name == "a.txt" }
        desk.viewing.open(node)
        val view = checkNotNull(until { it.view != null }.view)
        desk.viewing.seen()
        writing.open(view.file, view.way)
        wait { it != null }
    }

    private fun read(
        archive: File,
        way: String,
    ) = ZipFile(archive).use { it.getInputStream(it.getEntry(way)).reader().readText() }

    @Test
    fun `Save writes the file, and only Save`() {
        val file = text()
        begin(file)
        type(" two")
        assertTrue(wait { it?.isChanged == true }?.isChanged == true)
        assertEquals("one", file.readText())
        writing.save()
        wait { it?.isChanged == false && !it.isSaving }
        assertEquals("one two", file.readText())
        until { state -> state.items?.any { it.file == file && it.amount == 7L } == true }
    }

    @Test
    fun `back asks only when something is not saved`() {
        val file = text()
        begin(file)
        writing.back()
        assertNull(written)
        begin(file)
        type("!")
        writing.back()
        assertEquals(Doubt.LEAVING, written?.doubt)
        writing.stay()
        assertNull(written?.doubt)
        writing.back()
        writing.go()
        wait { it == null }
        assertEquals("one!", file.readText())
    }

    @Test
    fun `what was not saved is there again, unless it was given up`() {
        val file = text()
        begin(file)
        type(" two")
        writing.leave()
        Thread.sleep(300)
        assertEquals("one two", begin(file).script.text)
        until { it.notice == Notice.Restored }
        assertTrue(written?.isChanged == true)
        writing.giveUp()
        Thread.sleep(300)
        assertEquals("one", begin(file).script.text)
        assertEquals("one", file.readText())
    }

    @Test
    fun `a file that another app has changed is a question`() {
        val file = text()
        begin(file)
        type("!")
        file.writeText("from another app")
        writing.save()
        wait { it?.doubt == Doubt.CHANGED }
        assertEquals("from another app", file.readText())
        writing.copy()
        wait { it?.file?.name == "a (2).txt" && !it.isSaving }
        assertEquals("one!", download.resolve("a (2).txt").readText())
        assertEquals("from another app", file.readText())
    }

    @Test
    fun `letters that do not fit are a question`() {
        val file = download.resolve("a.txt").apply { writeBytes("שלום".toByteArray(charset("windows-1255"))) }
        begin(file)
        type("😀")
        writing.save()
        wait { it?.doubt == Doubt.LETTERS }
        writing.go()
        wait { it?.isChanged == false && !it.isSaving }
        assertEquals("שלום😀", file.readText())
    }

    @Test
    fun `a box is ticked while reading`() {
        val file = text("a.md", "- [ ] a")
        assertTrue(begin(file).isReading)
        written?.script?.tick(0)
        writing.touched()
        assertTrue(written?.isChanged == true)
        writing.turn()
        assertFalse(written?.isReading == true)
        writing.save()
        wait { it?.isChanged == false && !it.isSaving }
        assertEquals("- [x] a", file.readText())
    }

    @Test
    fun `a text in a ZIP is saved after a question, again and again`() {
        val archive = zip()
        beginInside(archive)
        listOf("one!", "one!!").forEach { wanted ->
            type("!")
            writing.save()
            assertEquals(Doubt.ARCHIVE, written?.doubt)
            assertTrue(read(archive, "Trip/a.txt") != wanted)
            writing.go()
            wait { it?.isChanged == false && !it.isSaving }
            assertEquals(wanted, read(archive, "Trip/a.txt"))
            until {
                it.opened?.work == null &&
                    it.opened
                        ?.inside
                        ?.contents
                        ?.isOld() == false
            }
        }
        assertEquals("stays", read(archive, "Trip/b.txt"))
        assertEquals(2, Archives(folder.root.resolve("more")).open(archive).files.size)
    }

    @Test
    fun `an archive that has changed meanwhile is not written, and nothing is lost`() {
        val archive = zip()
        beginInside(archive)
        type("!")
        archive.appendBytes(ByteArray(3))
        val before = archive.readBytes()
        writing.save()
        writing.go()
        wait { it?.isSaving == false && it.doubt == null }
        assertTrue(before.contentEquals(archive.readBytes()))
        assertEquals("one!", written?.script?.text)
        assertTrue(written?.isChanged == true)
    }

    @Test
    fun `beside an archive that cannot be changed goes a copy`() {
        val archive = download.resolve("Trip.tar.gz")
        val source = folder.newFolder("source")
        source.resolve("Trip").mkdir()
        source.resolve("Trip/a.txt").writeText("one")
        val command = listOf("tar", "czf", archive.path, "-C", source.path, "Trip")
        assertEquals(0, ProcessBuilder(command).start().waitFor())
        beginInside(archive)
        type("!")
        writing.save()
        assertEquals(Doubt.COPY, written?.doubt)
        writing.go()
        wait { it?.goal is Goal.OnPhone && !it.isSaving }
        assertEquals("one!", download.resolve("a.txt").readText())
        until { (it.notice as? Notice.SavedAs)?.name == "a.txt" }
    }

    @Test
    fun `what is no text goes to another app`() {
        val file = download.resolve("a.ts").apply { writeBytes(ByteArray(100) { (it % 5).toByte() }) }
        var isAsked = false // why: the answer comes from another thread
        writing.open(file) { isAsked = true }
        until { it.notice is Notice.Failed }
        Thread.sleep(100)
        assertTrue(isAsked)
        assertNull(written)
    }

    @Test
    fun `an empty page is there to write, and a long text only to read`() {
        assertFalse(begin(text("new.md", "")).isReading)
        val long = begin(text("long.log", "line\n".repeat(80_000)))
        assertTrue(long.isReading)
        assertFalse(long.canTurn)
    }
}
