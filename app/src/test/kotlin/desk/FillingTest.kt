package com.cleanzip.app.desk

import com.cleanzip.app.files.AppUse
import com.cleanzip.app.files.Spare
import com.cleanzip.app.files.Stuffing
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** What fills the phone, and how it gets room again. */
class FillingTest : OnDesk() {
    private fun file(
        name: String,
        time: Long = 1_000_000,
        fill: Byte = 1,
    ): File =
        download.resolve(name).apply {
            writeBytes(ByteArray(200_000) { fill })
            setLastModified(time)
        }

    private fun wait(test: (Filled) -> Boolean) =
        runBlocking {
            withTimeout(10_000) {
                desk.filling.state
                    .filterNotNull()
                    .first(test)
            }
        }

    private fun open(isCleaning: Boolean = false) = desk.filling.open(isCleaning).also { wait { it.fill.isDone } }

    private fun openDoubles(): Filled {
        open(isCleaning = true)
        desk.filling.turn(FillLine.Doubles)
        return wait { it.twins != null }
    }

    private fun question() = until { it.question != null }.question as Question.Delete

    private fun Filled.names() = items.map { it.file.name }

    @Test
    fun `a line opens with its files, and another touch closes it`() {
        file("a.mp4")
        file("b.jpg")
        open()
        val movies = FillLine.Of(Stuffing.MOVIES)
        desk.filling.turn(movies)
        assertEquals(listOf("a.mp4"), wait { it.open == movies }.names())
        desk.filling.turn(movies)
        assertNull(wait { it.open == null }.open)
    }

    @Test
    fun `what was ticked in another line is not deleted`() {
        val movie = file("a.mp4")
        file("b.jpg")
        open()
        desk.filling.turn(FillLine.Of(Stuffing.MOVIES))
        desk.filling.tick(movie)
        desk.filling.turn(FillLine.Of(Stuffing.PICTURES))
        assertEquals(emptyList<Any>(), wait { true }.ticked)
        desk.filling.delete()
        assertNull(desk.state.value.question)
        assertTrue(movie.exists())
    }

    @Test
    fun `into the bin it can come back, and the count is right again`() {
        val movie = file("a.mp4")
        file("b.mp4")
        open()
        desk.filling.turn(FillLine.Of(Stuffing.MOVIES))
        desk.filling.tick(movie)
        desk.filling.delete()
        question().go()
        val filled = wait { it.fill.bin == 200_000L }
        assertEquals(listOf("b.mp4"), filled.names())
        assertEquals(200_000L, filled.fill.sums[Stuffing.MOVIES])
        assertFalse(movie.exists())
        assertTrue(phone.walk().any { it.name == "a.mp4" })
    }

    @Test
    fun `for good frees the room at once`() {
        val movie = file("a.mp4")
        open()
        desk.filling.turn(FillLine.Of(Stuffing.MOVIES))
        desk.filling.tick(movie)
        desk.filling.delete()
        checkNotNull(question().goForGood)()
        until { (it.notice as? Notice.Deleted)?.isInBin == false }
        wait { it.fill.sums[Stuffing.MOVIES] == 0L }
        assertFalse(phone.walk().any { it.name == "a.mp4" })
    }

    @Test
    fun `one of the same files always stays`() {
        val all = listOf(file("a.jpg", 1_000_000), file("b.jpg", 2_000_000), file("c.jpg", 3_000_000))
        openDoubles()
        all.forEach(desk.filling::tick)
        assertEquals(setOf(all[0], all[1]), wait { true }.chosen)
    }

    @Test
    fun `one touch ticks all but the oldest, and the next one none`() {
        file("new.jpg", 9_000_000)
        val old = file("old.jpg", 1_000_000)
        openDoubles()
        desk.filling.tickAll()
        assertEquals(listOf("new.jpg"), wait { true }.ticked.map { it.file.name })
        desk.filling.tickAll()
        assertEquals(emptySet<File>(), wait { true }.chosen)
        assertTrue(old.exists())
    }

    @Test
    fun `when the one that stays is gone or another one now, nothing is deleted`() {
        val old = file("old.jpg", 1_000_000)
        val new = file("new.jpg", 9_000_000)
        openDoubles()
        desk.filling.tickAll()
        old.writeText("changed since then")
        desk.filling.delete()
        assertNull(desk.state.value.question)
        assertTrue(new.exists())
    }

    @Test
    fun `leaving ends the count, and coming back begins it`() {
        file("a.mp4")
        open()
        desk.filling.leave()
        assertNull(desk.filling.state.value)
        open()
        assertNotNull(desk.filling.state.value)
    }

    @Test
    fun `from one page to the other nothing stays open, and nothing is counted anew`() {
        val movie = file("a.mp4")
        open()
        desk.filling.turn(FillLine.Of(Stuffing.MOVIES))
        desk.filling.tick(movie)
        desk.filling.open(isCleaning = true)
        val now = wait { it.isCleaning }
        assertNull(now.open)
        assertEquals(emptyList<Any>(), now.ticked)
        assertTrue(now.fill.isDone)
    }

    @Test
    fun `double files that come later are found too, and the ones from before are not compared once more`() {
        listOf("a.jpg", "b.jpg").forEach { file(it) }
        open(isCleaning = true)
        assertEquals(1, wait { it.twins != null }.twins?.size)
        listOf("c.mp4", "d.mp4").forEach { name -> download.resolve(name).writeBytes(ByteArray(300_000) { 2 }) }
        desk.filling.again()
        val filled = wait { it.twins?.size == 2 }
        assertEquals(listOf(300_000L, 200_000L), filled.twins?.map { it.waste })
        assertEquals(4, filled.compared.size)
    }

    @Test
    fun `an installer can go only when its app is on the phone, and is counted once`() {
        val old = 1_000_000L
        file("mine.apk", old)
        file("mine (1).apk", old + 1)
        file("other.apk", old, fill = 2)
        installed.apks += listOf("mine.apk", "mine (1).apk")
        open(isCleaning = true)
        val filled = wait { it.twins != null }
        val installers = filled.fill.spare.getValue(Spare.INSTALLERS)
        assertEquals(setOf("mine.apk", "mine (1).apk"), installers.map { it.file.name }.toSet())
        val downloads = filled.fill.spare.getValue(Spare.DOWNLOADS)
        assertEquals(listOf("other.apk"), downloads.map { it.file.name })
        assertEquals(400_000L, filled.free) // the double one is an installer too
    }

    @Test
    fun `a folder that got a file while the question stood there is not deleted`() {
        val folder = phone.resolve("Old app").apply { mkdirs() }
        folder.setLastModified(1_000_000)
        open()
        desk.filling.turn(FillLine.Can(Spare.LEFTOVERS))
        desk.filling.tick(folder)
        desk.filling.delete()
        val question = question()
        folder.resolve("new.txt").writeText("x")
        checkNotNull(question.goForGood)()
        wait {
            it.fill.spare[Spare.LEFTOVERS]
                .orEmpty()
                .isEmpty()
        }
        assertTrue(folder.resolve("new.txt").exists())
    }

    @Test
    fun `the size of the apps comes when the person allows it`() {
        file("a.mp4")
        open()
        assertNull(wait { true }.cache)
        installed.uses = listOf(AppUse("a", "A", 900, 300), AppUse("b", "B", 500, 100))
        desk.filling.again()
        assertEquals(400L, wait { it.apps != null }.cache)
        assertEquals(400L, wait { true }.free)
    }

    @Test
    fun `after the cache is cleared it says how much came free`() {
        open()
        desk.clearing.begin()
        desk.clearing.end()
        assertNotNull(until { it.notice is Notice.Freed }.notice)
    }

    @Test
    fun `the bin is emptied after a question, and the count is right again`() {
        val movie = file("a.mp4")
        open()
        desk.filling.turn(FillLine.Of(Stuffing.MOVIES))
        desk.filling.tick(movie)
        desk.filling.delete()
        question().go()
        wait { it.fill.bin == 200_000L }
        desk.binning.empty(phone, desk.filling::again)
        val question = question()
        assertTrue(question.isForGood)
        question.go()
        wait { it.fill.bin == 0L && it.fill.isDone }
        assertFalse(phone.walk().any { it.name == "a.mp4" })
    }

    @Test
    fun `opened again, the last count is there at once`() {
        file("a.mp4")
        open()
        desk.filling.turn(FillLine.Huge)
        desk.filling.leave()
        desk.filling.open()
        val first = checkNotNull(desk.filling.state.value)
        assertTrue(first.fill.isDone)
        assertNull(first.open)
    }
}
