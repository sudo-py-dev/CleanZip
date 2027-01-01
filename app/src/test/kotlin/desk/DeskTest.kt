package com.cleanfolder.app.desk

import com.cleanfolder.app.engine.Answer
import com.cleanfolder.app.engine.Choice
import com.cleanfolder.app.engine.Lent
import com.cleanfolder.app.engine.PASSWORD
import com.cleanfolder.app.engine.Problem
import com.cleanfolder.app.engine.sample
import com.cleanfolder.app.engine.zip
import kotlinx.coroutines.flow.first
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.io.InputStream
import java.util.zip.GZIPOutputStream
import kotlin.random.Random

class DeskTest : OnDesk() {
    @Test
    fun `an archive opens in the list, and comes out beside it`() {
        open(download.zip("Trip.zip", "a.txt" to ByteArray(3), "b/c.txt" to ByteArray(4)))
        assertEquals(
            listOf("a.txt", "b"),
            desk.state.value.opened
                ?.inside
                ?.start
                ?.children
                ?.map { it.name },
        )
        val state = work()
        assertEquals(download.resolve("Trip"), state.fresh?.first)
        assertEquals(2, done().files)
        assertNull(state.opened)
        until { all -> all.items?.any { it.file.name == "Trip" } == true }
    }

    @Test
    fun `an archive from another part opens too`() {
        (1..5).forEach { download.sample("split.part00$it.rar") }
        open(download.resolve("split.part003.rar"))
        assertEquals(
            "split.part001.rar",
            desk.state.value.opened
                ?.inside
                ?.contents
                ?.file
                ?.name,
        )
        assertEquals("split", work().fresh?.first?.name)
    }

    @Test
    fun `a locked archive asks, asks again, and then works`() {
        val file = download.sample("rar5-hidden.rar")
        tap(file)
        assertFalse((until { it.question != null }.question as Question.Password).wasWrong)
        desk.answering.unlock("wrong")
        assertTrue(
            (until { (it.question as? Question.Password)?.wasWrong == true }.question as Question.Password).wasWrong,
        )
        desk.answering.unlock(PASSWORD)
        until { it.opened?.inside != null }
        assertEquals(9, work().run { done().files }) // it does not ask a second time
    }

    @Test
    fun `a locked archive that shows its names asks when it is extracted`() {
        open(download.sample("rar4-locked.rar"))
        assertTrue(work().question is Question.Password)
        desk.answering.unlock(PASSWORD)
        assertEquals(9, until { it.fresh != null }.run { done().files })
    }

    @Test
    fun `without a password the list is as before`() {
        tap(download.sample("rar5-hidden.rar"))
        until { it.question != null }
        desk.answering.leaveQuestion()
        assertNull(desk.state.value.opened)
        assertNull(desk.state.value.question)
    }

    @Test
    fun `the same name asks, and the answer counts`() {
        download.resolve("Trip").mkdir()
        download.resolve("Trip/a.txt").writeText("old")
        open(download.zip("Trip.zip", "a.txt" to "new".toByteArray()))
        val question = work().question as Question.SameName
        assertEquals("a.txt", question.name)
        question.answer(Answer(Choice.KEEP_BOTH, false))
        until { it.fresh != null }
        assertEquals("old", download.resolve("Trip/a.txt").readText())
        assertEquals("new", download.resolve("Trip/a (2).txt").readText())
    }

    @Test
    fun `Stop works while it waits for an answer`() {
        download.resolve("Trip").mkdir()
        download.resolve("Trip/a.txt").writeText("old")
        open(download.zip("Trip.zip", "a.txt" to "new".toByteArray()))
        work()
        desk.jobs.all.value
            .last()
            .let { desk.jobs.stop(it.id) }
        assertTrue(until { it.notice != null }.notice is Notice.Stopped)
        assertEquals("old", download.resolve("Trip/a.txt").readText())
    }

    @Test
    fun `only chosen files come out`() {
        open(download.zip("Trip.zip", "a.txt" to ByteArray(3), "b.txt" to ByteArray(4)))
        val nodes =
            checkNotNull(
                desk.state.value.opened
                    ?.inside,
            ).start.children
        nodes.forEach(desk.choosing::turn)
        desk.choosing.turn(nodes.first())
        assertEquals(
            setOf(1),
            desk.state.value.opened
                ?.chosen,
        )
        work()
        assertEquals(listOf("b.txt"), download.resolve("Trip").list()?.asList())
    }

    @Test
    fun `another place gets the folder`() {
        open(download.zip("Trip.zip", "a.txt" to ByteArray(3)))
        val music = phone.resolve("Music").apply { mkdir() }
        desk.extract(Course(music))
        until { it.fresh != null }
        assertTrue(music.resolve("Trip/a.txt").isFile)
        assertFalse(download.resolve("Trip").exists())
    }

    private fun pick(vararg files: File) {
        desk.go(download)
        until { state -> files.all { file -> state.items.orEmpty().any { it.file == file } } }
        desk.compressing.begin()
        files.forEach(desk.compressing::turn)
    }

    @Test
    fun `archives that are ticked come out one after the other, each in a folder of its own`() {
        pick(download.zip("a.zip", "1.txt" to ByteArray(1)), download.zip("b.zip", "2.txt" to ByteArray(1)))
        desk.extract(Course(showsFiles = true))
        until { state -> state.jobs.size == 2 && state.jobs.none { it.isOpen } }
        assertTrue(download.resolve("a/1.txt").isFile && download.resolve("b/2.txt").isFile)
        assertEquals(download, desk.state.value.folder)
    }

    @Test
    fun `without a folder of its own files lie beside the archive, and with the tick they are shown`() {
        open(download.zip("Trip.zip", "a.txt" to ByteArray(3)))
        desk.extract(Course(hasOwnFolder = false))
        until { it.jobs.singleOrNull()?.isOpen == false }
        assertTrue(download.resolve("a.txt").isFile)
        open(download.resolve("Trip.zip"))
        desk.extract(Course(showsFiles = true))
        until { it.folder == download.resolve("Trip") }
    }

    @Test
    fun `chosen files of the phone go only after the question`() {
        val gone = download.resolve("gone").apply { mkdir() }
        gone.resolve("a.txt").writeText("x")
        download.resolve("stays.txt").writeText("x")
        pick(gone)
        desk.picking.delete()
        val question = until { it.question != null }.question as Question.Delete
        assertTrue(question.hasFolders)
        assertTrue(gone.isDirectory)
        question.go()
        until { it.notice is Notice.Deleted }
        assertEquals(listOf("stays.txt"), download.list()?.asList())
    }

    @Test
    fun `another name never takes the place of another file`() {
        val file = download.resolve("a.txt").apply { writeText("one") }
        download.resolve("b.txt").writeText("two")
        desk.picking.rename(file, "b")
        assertEquals("two", download.resolve("b.txt").readText())
        assertEquals("one", checkNotNull(desk.state.value.fresh).first.readText())
    }

    @Test
    fun `broken things say what is wrong, and the list stays`() {
        val file = download.resolve("bad.zip").apply { writeText("no archive") }
        tap(file)
        val state = until { it.notice != null }
        assertTrue((state.notice as Notice.Failed).problem is Problem.Unreadable)
        assertNull(state.opened)
    }

    private fun big(name: String) = download.zip(name, *Array(5) { "$it.bin" to Random(it).nextBytes(8_000_000) })

    @Test
    fun `work goes on in another folder, and nobody is disturbed there`() {
        open(big("Trip.zip"))
        val other = phone.zip("Other.zip", "a.txt" to ByteArray(1))
        desk.extract()
        desk.go(phone)
        assertEquals(
            "Trip.zip",
            desk.state.value.nextJob
                ?.file
                ?.name,
        )
        open(other)
        val state = until { !it.jobs.single().isOpen }
        assertEquals(5, done().files)
        assertEquals("Other.zip", state.opened?.item?.name)
        assertNull(state.fresh)
        desk.showMade(state.jobs.single())
        assertEquals(download.resolve("Trip"), desk.state.value.folder)
    }

    @Test
    fun `an archive that is opened again shows its work`() {
        open(big("Trip.zip"))
        desk.extract()
        desk.extract()
        desk.back()
        assertNull(desk.state.value.opened)
        tap(download.resolve("Trip.zip"))
        val again = desk.state.value
        assertEquals(1, again.jobs.size)
        assertTrue(again.opened?.work != null)
        assertEquals(again.jobs.single(), again.nextJob)
        desk.jobs.all.value
            .last()
            .let { desk.jobs.stop(it.id) }
        assertTrue(until { it.notice != null }.notice is Notice.Stopped)
    }

    private fun lend(
        name: String,
        open: () -> InputStream,
    ) = desk.visiting.bring(Lent(name, null, open))

    private fun lentLeft() =
        folder.root
            .resolve("borrowed")
            .list()
            .orEmpty()
            .size

    @Test
    fun `a lent archive is opened, comes out in Download, and its files are shown`() {
        val archive = folder.root.zip("Trip.zip", "a.txt" to ByteArray(3))
        desk.go(phone)
        lend("Trip.zip", archive::inputStream)
        val opened = until { it.opened?.inside != null }
        assertTrue(opened.isGuest)
        assertNull(opened.coming)
        desk.extract()
        val state = until { all -> all.items?.any { it.file.name == "a.txt" } == true }
        assertEquals(download.resolve("Trip"), state.folder)
        assertTrue(state.isGuest)
        assertFalse(
            desk
                .apply { up() }
                .state.value.isGuest,
        )
        gone()
    }

    /** The copy goes on another thread. */
    private fun gone() {
        val end = System.nanoTime() + 5_000_000_000
        while (lentLeft() > 0 && System.nanoTime() < end) Thread.sleep(10)
        assertEquals(0, lentLeft())
    }

    @Test
    fun `a lent archive that is closed is removed, and Download is shown`() {
        val archive = folder.root.zip("Trip.zip", "a.txt" to ByteArray(3))
        lend("no ending", archive::inputStream)
        until { it.opened?.inside != null }
        assertTrue(desk.back())
        assertEquals(download, desk.state.value.folder)
        gone()
    }

    @Test
    fun `a lent file that is no archive says so in Download`() {
        lend("a.zip") { "no archive".byteInputStream() }
        val state = until { it.notice != null && it.folder == download }
        assertTrue((state.notice as Notice.Failed).problem is Problem.Unreadable)
        gone()
    }

    @Test
    fun `a newer lent archive wins, and Stop ends the coming`() {
        val slow =
            object : InputStream() {
                override fun read(): Int = 0.also { Thread.sleep(5) }

                override fun read(some: ByteArray): Int = 1.also { Thread.sleep(5) }
            }
        lend("old.zip") { slow }
        until { it.coming != null }
        val archive = folder.root.zip("New.zip", "a.txt" to ByteArray(3))
        lend("New.zip", archive::inputStream)
        assertEquals("New.zip", until { it.opened?.inside != null }.opened?.item?.name)
        lend("old.zip") { slow }
        desk.visiting.stop()
        assertNull(desk.state.value.coming)
        desk.back()
        gone()
    }

    @Test
    fun `a job that fails far away says its name`() {
        open(download.sample("rar4-locked.rar"))
        desk.extract()
        desk.answering.leaveQuestion()
        until { it.jobs.isEmpty() }
        desk.answering.unlock("wrong")
        desk.go(phone)
        val state = until { it.notice != null }
        assertEquals("rar4-locked.rar", (state.notice as Notice.Failed).name)
        assertNull(state.question)
    }

    @Test
    fun `Back closes the archive, then goes up, then leaves`() {
        open(download.zip("Trip.zip", "a.txt" to ByteArray(3)))
        assertTrue(desk.back())
        assertNull(desk.state.value.opened)
        assertTrue(desk.back())
        assertEquals(phone, desk.state.value.folder)
        assertFalse(desk.back())
        desk.compressing.begin()
        assertTrue(desk.back())
        assertNull(desk.state.value.picked)
    }

    @Test
    fun `a folder that was deleted meanwhile leads to the start`() {
        val gone = phone.resolve("Gone").apply { mkdir() }
        desk.go(gone)
        gone.delete()
        desk.refresh()
        until { it.folder == download && it.items != null }
    }

    @Test
    fun `a small archive that becomes huge asks first, when it opens and when it is extracted`() {
        val bomb = download.resolve("bomb.tar.gz")
        GZIPOutputStream(bomb.outputStream()).use { out -> repeat(3) { out.write(ByteArray(4_000_000)) } }
        tap(bomb)
        assertTrue(until { it.question != null }.question is Question.Huge)
        desk.answering.leaveQuestion()
        assertNull(desk.state.value.opened)
        val file = download.zip("big.zip", "a.bin" to ByteArray(12_000_000))
        open(file)
        assertEquals(12_000_000L, (work().question as Question.Huge).size)
        assertFalse(download.resolve("big").exists())
        desk.answering.allowHuge()
        until { it.fresh != null || it.opened == null }
        assertEquals(12_000_000L, download.resolve("big/a.bin").length())
    }

    @Test
    fun `the time that is left is only told when it is known`() {
        assertNull(secondsLeft(500, 0.5f))
        assertNull(secondsLeft(5_000, 0.001f))
        assertEquals(11, secondsLeft(10_000, 0.5f))
    }
}
