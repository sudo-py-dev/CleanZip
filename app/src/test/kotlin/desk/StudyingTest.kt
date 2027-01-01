package com.cleanfolder.app.desk

import com.cleanfolder.app.office.Book
import com.cleanfolder.app.office.OfficeSamples
import com.cleanfolder.app.office.Story
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/** Opening the files of Word, Excel and PowerPoint. */
class StudyingTest : OnDesk() {
    private fun sample(name: String) = OfficeSamples.file(name).copyTo(download.resolve(name))

    private fun study() =
        runBlocking {
            withTimeout(20_000) {
                desk.studying.state
                    .filterNotNull()
                    .first()
            }
        }

    private fun refused(file: File): Notice? {
        val asked = CountDownLatch(1)
        desk.studying.open(file) { asked.countDown() }
        assertTrue(asked.await(10, TimeUnit.SECONDS))
        assertNull(desk.studying.state.value)
        return desk.state.value.notice
    }

    @Test
    fun `it opens where the person stopped, and the file stays as it is`() {
        val file = sample("trip.docx")
        val before = file.readBytes()
        desk.studying.open(file)
        val first = study()
        assertTrue(first.office is Story)
        assertEquals(0, first.start)
        desk.studying.reached(3)
        runBlocking { withTimeout(5_000) { while (marks.find(file) != 3) kotlinx.coroutines.delay(5) } }
        desk.studying.leave()
        assertNull(desk.studying.state.value)
        desk.studying.open(file)
        assertEquals(3, study().start)
        assertArrayEquals(before, file.readBytes())
    }

    @Test
    fun `a table opens on the sheet of the last time, also when there are less now`() {
        val file = sample("budget.xlsx")
        marks.keep(file, 99)
        desk.studying.open(file)
        assertTrue(study().office is Book)
        assertEquals(2, study().start)
    }

    @Test
    fun `slides open on the page of a PDF, and the printer gets them`() {
        desk.studying.open(sample("show.pptx"))
        val read =
            runBlocking {
                withTimeout(20_000) {
                    desk.reading.state
                        .filterNotNull()
                        .first()
                }
            }
        assertNotNull(read.press)
        assertNull(desk.studying.state.value)
        assertNull(desk.state.value.notice)
    }

    @Test
    fun `an old PowerPoint file says that only its words are here`() {
        desk.studying.open(sample("show.ppt"))
        runBlocking {
            withTimeout(20_000) {
                desk.reading.state
                    .filterNotNull()
                    .first()
            }
        }
        assertEquals(Notice.OnlyWords, desk.state.value.notice)
    }

    @Test
    fun `a broken one goes to another app`() {
        val file = download.resolve("half.docx")
        file.writeBytes(OfficeSamples.file("trip.docx").readBytes().copyOf(3_000))
        assertTrue(refused(file) is Notice.Failed)
    }

    @Test
    fun `with a password it says so, and offers another app`() {
        val file = download.resolve("closed.odt")
        ZipOutputStream(file.outputStream()).use { zip ->
            mapOf("META-INF/manifest.xml" to "<m><file-entry><encryption-data/></file-entry></m>", "content.xml" to "?")
                .forEach { (name, text) ->
                    zip.putNextEntry(ZipEntry(name))
                    zip.write(text.toByteArray())
                }
        }
        assertEquals(Notice.LockedOffice, refused(file))
    }
}
