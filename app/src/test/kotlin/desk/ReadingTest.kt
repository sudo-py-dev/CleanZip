package com.cleanfolder.app.desk

import android.graphics.BitmapFactory
import com.cleanfolder.app.settings.SavedMarks
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.robolectric.RuntimeEnvironment
import java.io.File
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/** Opening a PDF, its password, and what is made from it. */
class ReadingTest : OnDesk() {
    private fun pdf(vararg pages: String) = download.resolve("Plan.pdf").apply { writeText(pages.joinToString("\n")) }

    private fun read() =
        runBlocking {
            withTimeout(10_000) {
                desk.reading.state
                    .filterNotNull()
                    .first()
            }
        }

    private fun locked(wasWrong: Boolean) =
        runBlocking {
            withTimeout(10_000) {
                desk.reading.locked
                    .filterNotNull()
                    .first { it.wasWrong == wasWrong }
            }
        }

    @Test
    fun `it opens on the page where the person stopped, also when it is shorter now`() {
        val file = pdf("a", "b", "c")
        desk.reading.open(file)
        assertEquals(0, read().start)
        desk.reading.reached(2)
        runBlocking { withTimeout(5_000) { while (marks.find(file) != 2) kotlinx.coroutines.delay(5) } }
        desk.reading.leave()
        assertNull(desk.reading.state.value)
        pdf("a", "b")
        desk.reading.open(file)
        assertEquals(1, read().start)
    }

    @Test
    @org.robolectric.annotation.Config(sdk = [35])
    fun `with a password it asks, asks again, and opens`() {
        desk.reading.open(pdf("locked", "b"))
        locked(wasWrong = false)
        desk.reading.unlock("no")
        locked(wasWrong = true)
        desk.reading.unlock("open")
        assertTrue(read().isLocked)
        assertNull(desk.reading.locked.value)
    }

    @Test
    fun `an Android that knows no passwords says so, and offers another app`() {
        val asked = CountDownLatch(1)
        desk.reading.open(pdf("locked")) { asked.countDown() }
        assertTrue(asked.await(5, TimeUnit.SECONDS))
        assertEquals(Notice.LockedPdf, desk.state.value.notice)
    }

    @Test
    fun `a broken one goes to another app`() {
        val asked = CountDownLatch(1)
        desk.reading.open(pdf("broken")) { asked.countDown() }
        assertTrue(asked.await(5, TimeUnit.SECONDS))
        assertNull(desk.reading.state.value)
    }

    @Test
    fun `a page becomes a picture beside the PDF, and never takes the place of another one`() {
        desk.reading.open(pdf("a", "b"))
        read()
        download.resolve("Plan 2.png").writeText("mine")
        desk.reading.savePicture(1)
        val name = (until { it.notice is Notice.SavedAs }.notice as Notice.SavedAs).name
        assertFalse(name == "Plan 2.png")
        val picture = BitmapFactory.decodeFile(download.resolve(name).path)
        assertEquals(1785, picture.width)
        assertEquals("mine", download.resolve("Plan 2.png").readText())
        assertEquals(3, download.list()?.size)
    }

    @Test
    fun `a picture to send stays out of the folder`() {
        desk.reading.open(pdf("a"))
        read()
        val made = CountDownLatch(1)
        val place = ArrayList<File>()
        desk.reading.lendPicture(0) {
            place += it
            made.countDown()
        }
        assertTrue(made.await(10, TimeUnit.SECONDS))
        assertEquals("Plan 1.png", place.single().name)
        assertEquals(listOf("Plan.pdf"), download.list()?.asList())
    }

    @Test
    fun `without a history no page is kept, and clearing forgets all`() {
        val store = RuntimeEnvironment.getApplication().getSharedPreferences("m", 0)
        var isWanted = true
        val marks = SavedMarks(store) { isWanted }
        marks.keep(File("/a.pdf"), 7)
        marks.keep(File("/b.pdf"), 3)
        marks.keep(File("/a.pdf"), 8)
        assertEquals(8, marks.find(File("/a.pdf")))
        marks.keep(File("/b.pdf"), 0)
        assertEquals(0, marks.find(File("/b.pdf")))
        isWanted = false
        marks.keep(File("/a.pdf"), 9)
        assertEquals(0, marks.find(File("/a.pdf")))
        isWanted = true
        marks.keep(File("/a.pdf"), 9)
        marks.clear()
        assertEquals(0, marks.find(File("/a.pdf")))
    }
}
