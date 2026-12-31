package com.cleanzip.app.desk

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

    private fun open() = desk.filling.open().also { wait { it.fill.isDone } }

    private fun openDoubles(): Filled {
        open()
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
        desk.filling.tickDoubles()
        assertEquals(listOf("new.jpg"), wait { true }.ticked.map { it.file.name })
        desk.filling.tickDoubles()
        assertEquals(emptySet<File>(), wait { true }.chosen)
        assertTrue(old.exists())
    }

    @Test
    fun `when the one that stays is gone or another one now, nothing is deleted`() {
        val old = file("old.jpg", 1_000_000)
        val new = file("new.jpg", 9_000_000)
        openDoubles()
        desk.filling.tickDoubles()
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
}
