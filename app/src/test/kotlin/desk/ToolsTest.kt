package com.cleanfolder.app.desk

import com.cleanfolder.app.engine.Bench
import com.cleanfolder.app.engine.Format
import com.cleanfolder.app.engine.Lent
import com.cleanfolder.app.engine.PASSWORD
import com.cleanfolder.app.engine.Problem
import com.cleanfolder.app.engine.Recipe
import com.cleanfolder.app.engine.damage
import com.cleanfolder.app.engine.sample
import com.cleanfolder.app.engine.zip
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.io.RandomAccessFile

/** The rare work, with the real engine. */
class ToolsTest : OnDesk() {
    private val bench by lazy { Bench(folder.newFolder("bench")) }

    private fun trip(name: String = "Trip.zip") = download.zip(name, "a.txt" to ByteArray(3), "b/c.txt" to ByteArray(4))

    /** Waits until all work is over and an archive that is open was read. */
    private fun ended() = until { state -> state.jobs.isNotEmpty() && state.jobs.none { it.isOpen } && isRead(state) }

    private fun isRead(state: DeskState) =
        state.opened == null ||
            state.opened.inside
                ?.contents
                ?.isOld() == false ||
            state.question != null

    private fun choose(name: String) {
        val inside =
            checkNotNull(
                desk.state.value.opened
                    ?.inside,
            )
        desk.choosing.turn(inside.root.files().first { it.name == name })
    }

    private fun com.cleanfolder.app.inside.Node.files(): List<com.cleanfolder.app.inside.Node> =
        if (children.isEmpty()) listOf(this) else children.flatMap { it.files() }

    private fun names() =
        desk.state.value.opened
            ?.inside
            ?.contents
            ?.files
            ?.map { it.way }

    @Test
    fun `a test says that all is fine, or how many are broken, and the archive stays open`() {
        open(trip())
        desk.tools.test()
        val fine = ended().notice as Notice.Tested
        assertEquals(2 to 0, fine.files to fine.broken)
        assertEquals(
            "Trip.zip",
            desk.state.value.opened
                ?.item
                ?.name,
        )
        open(trip("Bad.zip").apply { damage(37, 2) })
        desk.tools.test()
        assertEquals(1, (ended().notice as Notice.Tested).broken)
    }

    @Test
    fun `a locked archive asks for its password, and then the same work goes on`() {
        open(download.sample("rar5-locked.rar"))
        desk.tools.test()
        until { it.question is Question.Password }
        desk.answering.unlock("wrong")
        assertTrue(
            (until { (it.question as? Question.Password)?.wasWrong == true }.question as Question.Password).wasWrong,
        )
        desk.answering.unlock(PASSWORD)
        assertEquals(9, (until { it.notice != null }.notice as Notice.Tested).files)
    }

    @Test
    fun `converted, the old one stays and the new one is shown above it`() {
        val rar = download.sample("rar4.rar")
        open(rar)
        desk.tools.convert(Recipe(emptyList(), download.resolve("rar4.7z"), Format.SEVEN_ZIP))
        val state = until { it.fresh != null }
        assertEquals("rar4.7z", state.fresh?.first?.name)
        assertEquals(rar, state.fresh?.beside)
        assertNull(state.opened)
        assertTrue(rar.exists())
    }

    @Test
    fun `chosen files are deleted only after the question, and the archive shows what is left`() {
        open(trip())
        desk.changing.delete()
        assertNull(desk.state.value.question)
        choose("a.txt")
        desk.changing.delete()
        val asked = desk.state.value.question as Question.Delete
        assertEquals(listOf("a.txt") to "Trip.zip", asked.things.map { it.name } to asked.archive)
        assertTrue(asked.isForGood)
        desk.answering.leaveQuestion()
        assertEquals(2, names()?.size)
        desk.changing.delete()
        (desk.state.value.question as Question.Delete).go()
        val state = ended()
        until {
            it.opened
                ?.inside
                ?.contents
                ?.files
                ?.size == 1
        }
        assertEquals(1, (state.notice as Notice.Changed).deleted)
        assertEquals(listOf("b/c.txt"), names())
        assertEquals(
            emptySet<Int>(),
            desk.state.value.opened
                ?.chosen,
        )
    }

    @Test
    fun `files are chosen in any folder and go into the folder that was open`() {
        val zip = trip()
        val song = phone.resolve("Music/song.mp3").apply { parentFile?.mkdir() }.apply { writeText("la") }
        open(zip)
        desk.changing.beginAdding("b")
        assertNull(desk.state.value.opened)
        desk.go(song.parentFile)
        until { it.items?.size == 1 }
        desk.compressing.turn(song)
        desk.changing.add()
        assertEquals(
            zip,
            desk.state.value.opened
                ?.item,
        )
        until {
            it.opened
                ?.inside
                ?.contents
                ?.files
                ?.size == 3
        }
        assertTrue(names().orEmpty().contains("b/song.mp3"))
        assertEquals(1, (ended().notice as Notice.Changed).added)
    }

    @Test
    fun `without adding, the archive is shown again, and it never goes into itself`() {
        val zip = trip()
        open(zip)
        desk.changing.beginAdding("")
        assertTrue(desk.back())
        assertEquals(zip, until { it.opened?.inside != null }.opened?.item)
        assertNull(desk.state.value.picked)
        desk.changing.beginAdding("")
        desk.compressing.turn(zip)
        desk.changing.add()
        assertEquals(emptyList<Job>(), desk.jobs.all.value)
    }

    @Test
    fun `adding to a RAR or deleting in it offers a ZIP copy, and the RAR stays`() {
        val rar = download.sample("rar4.rar")
        val before = rar.readBytes().toList()
        open(rar)
        choose("smallfile1.bin")
        desk.changing.delete()
        val asked = desk.state.value.question as Question.Change
        assertTrue(asked.isDeleting)
        asked.go()
        assertEquals("rar4.zip", until { it.fresh != null }.fresh?.first?.name)
        assertEquals(before, rar.readBytes().toList())
        open(download.resolve("rar4.zip"))
        assertEquals(8, names()?.size)
    }

    @Test
    fun `a ZIP that ended too early is repaired beside it, and the number of lost files is told`() {
        val zip = trip()
        val list = zip.readBytes().indexOfFirstMark()
        RandomAccessFile(zip, "rw").use { it.setLength(list - 5) } // the second file is not whole
        open(zip)
        desk.tools.mend(zip)
        val state = until { it.fresh != null }
        assertEquals("Trip.fixed.zip", state.fresh?.first?.name)
        assertEquals(1 to 1, (state.notice as Notice.Mended).run { files to lost })
        assertTrue(zip.exists())
        open(download.resolve("Trip.fixed.zip"))
        assertEquals(listOf("a.txt"), names())
    }

    private fun ByteArray.indexOfFirstMark() =
        (0..size - 4).first { decodeToString(it, it + 4) == "PK\u0001\u0002" }.toLong()

    @Test
    fun `rubbish cannot be repaired, and says so with its name`() {
        val zip = download.resolve("x.zip").apply { writeText("rubbish") }
        tap(zip)
        until { it.notice != null }
        desk.tools.mend(zip)
        val failed = until { (it.notice as? Notice.Failed)?.name != null }.notice as Notice.Failed
        assertEquals("x.zip", failed.name)
        assertTrue(failed.problem is Problem.Unreadable)
        assertEquals(listOf("x.zip"), download.list()?.asList())
    }

    @Test
    fun `a new name keeps the ending, gets a number when it exists, and the archive stays open`() {
        open(trip())
        download.resolve("Sea.zip").writeText("mine")
        desk.changing.rename("Sea")
        assertEquals("Sea (2).zip", until { it.opened?.inside != null }.opened?.item?.name)
        assertEquals("mine", download.resolve("Sea.zip").readText())
        desk.changing.rename("../out")
        until { it.opened?.inside != null }
        assertEquals(
            download,
            desk.state.value.opened
                ?.item
                ?.parentFile,
        )
    }

    @Test
    fun `the facts are of the open archive, and none when it is gone`() {
        val zip = trip()
        open(zip)
        assertEquals("ZIP", runBlocking { desk.tools.facts() }?.format)
        zip.delete()
        assertNull(runBlocking { desk.tools.facts() })
    }

    @Test
    fun `a lent archive converts into Download`() {
        val source = bench.phone.zip("Lent.zip", "a.txt" to ByteArray(3))
        desk.visiting.bring(Lent("Lent.zip", source.length()) { source.inputStream() })
        until { it.opened?.inside != null }
        desk.tools.convert(Recipe(emptyList(), download.resolve("Lent.tar"), Format.TAR))
        until { it.folder == download && it.opened == null }
        assertTrue(download.resolve("Lent.tar").exists())
    }

    @Test
    fun `without a password an open copy of a locked archive is not made by surprise`() {
        open(download.sample("rar5-locked.rar"))
        desk.answering.unlock("\u05E1\u05D5\u05D3")
        choose("smallfile1.bin")
        desk.changing.delete()
        (desk.state.value.question as Question.Change).go()
        assertTrue((until { it.notice != null }.notice as Notice.Failed).problem is Problem.ZipPassword)
        assertEquals(listOf("rar5-locked.rar"), download.list()?.asList())
    }

    private fun File.zipOf(name: String) = zip(name, "a.txt" to ByteArray(1))

    @Test
    fun `Stop while it is changed leaves it as it was`() {
        val zip = download.zipOf("Big.zip")
        val before = zip.readBytes().toList()
        val big = phone.resolve("big.bin").apply { writeBytes(kotlin.random.Random(1).nextBytes(30_000_000)) }
        open(zip)
        desk.changing.beginAdding("")
        desk.go(phone)
        desk.compressing.turn(big)
        desk.changing.add()
        desk.jobs.stop(
            desk.jobs.all.value
                .last()
                .id,
        )
        assertTrue(ended().notice is Notice.Stopped)
        assertEquals(before, zip.readBytes().toList())
    }

    @Test
    fun `a password is kept only when that was ticked, and only once it is known to be right`() {
        tap(download.sample("rar5-hidden.rar"))
        until { it.question != null }
        desk.answering.unlock("wrong", keeps = true)
        until { (it.question as? Question.Password)?.wasWrong == true }
        desk.answering.unlock(PASSWORD)
        until { it.opened?.inside != null }
        assertEquals(emptyList<Pair<String, String>>(), kept)
        open(download.sample("rar5-locked.rar"))
        desk.tools.test()
        until { it.question != null }
        desk.answering.unlock("wrong", keeps = true)
        until { (it.question as? Question.Password)?.wasWrong == true }
        assertEquals(emptyList<Pair<String, String>>(), kept)
        desk.answering.unlock(PASSWORD, keeps = true)
        until { it.notice != null }
        assertEquals(listOf("rar5-locked.rar" to PASSWORD), kept)
    }
}
