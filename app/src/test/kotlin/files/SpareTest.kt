package com.cleanfolder.app.files

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.io.RandomAccessFile

/** What can go, and what never may. */
class SpareTest {
    @get:Rule val folder = TemporaryFolder()
    private val day = 24 * 60 * 60 * 1_000L

    private fun file(
        path: String,
        daysOld: Long,
        size: Long = 10,
    ): File =
        folder.root.resolve(path).apply {
            parentFile?.mkdirs()
            RandomAccessFile(this, "rw").use { it.setLength(size) }
            setLastModified(System.currentTimeMillis() - daysOld * day)
        }

    private fun empty(
        path: String,
        daysOld: Long = 5,
    ) = folder.root.resolve(path).apply {
        mkdirs()
        walkBottomUp().forEach { it.setLastModified(System.currentTimeMillis() - daysOld * day) }
    }

    private fun namesOf(spare: Spare) =
        checkNotNull(fillOf(folder.root, { false }))
            .spare
            .getValue(spare)
            .map { it.file.relativeTo(folder.root).path }
            .toSet()

    @Test
    fun `an empty folder can go, with all empty ones in it, but the usual ones stay`() {
        empty("Old app/a/b")
        empty("Old app/c")
        empty("Old app")
        empty("DCIM")
        empty("Download")
        empty("Android/data/app")
        empty(".CleanFolder")
        file("Work/a.txt", 5)
        empty("Work/x")
        assertEquals(setOf("Old app", "Work/x"), namesOf(Spare.LEFTOVERS))
    }

    @Test
    fun `a folder that was made today stays, and the one around it too`() {
        empty("App/new", daysOld = 0)
        folder.root.resolve("App").setLastModified(1_000_000)
        assertEquals(emptySet<String>(), namesOf(Spare.LEFTOVERS))
    }

    @Test
    fun `a hidden file keeps its folder`() {
        file("App/.nomedia", 9, size = 0)
        folder.root.resolve("App").setLastModified(1_000_000)
        assertEquals(emptySet<String>(), namesOf(Spare.LEFTOVERS))
    }

    @Test
    fun `broken downloads can go from the next day on`() {
        file("Download/film.mp4.crdownload", 2)
        file("Download/now.zip.part", 0)
        file("Download/Trip.part1.rar", 2)
        assertEquals(setOf("Download/film.mp4.crdownload"), namesOf(Spare.LEFTOVERS))
    }

    @Test
    fun `old previews are one thing`() {
        repeat(3) { file("DCIM/.thumbnails/$it.jpg", 400) }
        val fill = checkNotNull(fillOf(folder.root, { false }))
        val previews = fill.spare.getValue(Spare.LEFTOVERS).single()
        assertEquals(30L, previews.amount)
        assertTrue(previews.isFolder)
        assertTrue(previews.isAsCounted())
    }

    @Test
    fun `old downloads and old big files are two lists`() {
        file("Download/letter.pdf", 100)
        file("Download/huge.zip", 500, 20_000_000)
        file("Download/new.pdf", 10)
        file("Movies/old.mp4", 400, 20_000_000)
        file("Movies/small.mp4", 400)
        file("Movies/new.mp4", 100, 20_000_000)
        assertEquals(setOf("Download/letter.pdf", "Download/huge.zip"), namesOf(Spare.DOWNLOADS))
        assertEquals(setOf("Movies/old.mp4"), namesOf(Spare.OLD))
    }

    @Test
    fun `a folder that is not empty any more is not what was counted`() {
        val old = empty("Old/a")
        val item = Item(old, Kind.FOLDER, 0)
        assertTrue(item.isAsCounted())
        old.resolve("b.txt").writeText("x")
        assertFalse(item.isAsCounted())
    }
}
