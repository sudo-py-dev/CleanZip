package com.cleanfolder.app.files

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.nio.file.Files

/** What fills a storage, and which files are there twice. */
class FillTest {
    @get:Rule val folder = TemporaryFolder()

    private fun file(
        path: String,
        size: Int,
        fill: Byte = 1,
        time: Long = 1_000_000,
    ): File =
        folder.root.resolve(path).apply {
            parentFile?.mkdirs()
            writeBytes(ByteArray(size) { fill })
            setLastModified(time)
        }

    private fun fill() = checkNotNull(fillOf(folder.root, { false }))

    private fun twins() = checkNotNull(twinsOf(fill().alike, { false }))

    @Test
    fun `each file is counted once, in its kind, also hidden ones`() {
        file("a.mp4", 700)
        file("DCIM/b.jpg", 300)
        file("DCIM/.thumbs/c.jpg", 50)
        file("Download/d.zip", 20)
        file("Download/e.pdf", 10)
        file("Download/f.docx", 5)
        file("Download/g", 1)
        val fill = fill()
        val sums =
            mapOf(
                Stuffing.MOVIES to 700L,
                Stuffing.PICTURES to 350L,
                Stuffing.MUSIC to 0L,
                Stuffing.ARCHIVES to 20L,
                Stuffing.DOCUMENTS to 15L,
                Stuffing.OTHERS to 1L,
            )
        assertEquals(sums, fill.sums)
        assertEquals(7, fill.files)
        assertTrue(fill.isDone)
    }

    @Test
    fun `the bin is counted for itself, and its files are never shown`() {
        file(".CleanFolder/1-1-1/a.mp4", 90)
        file("b.mp4", 10)
        val fill = fill()
        assertEquals(90L, fill.bin)
        assertEquals(10L, fill.sums[Stuffing.MOVIES])
        assertEquals(listOf("b.mp4"), fill.biggest.getValue(Stuffing.MOVIES).map { it.file.name })
    }

    @Test
    fun `what a link leads to is not counted twice, and a circle ends`() {
        file("a/b.mp4", 10)
        Files.createSymbolicLink(folder.root.resolve("a/again").toPath(), folder.root.toPath())
        assertEquals(10L, fill().sums[Stuffing.MOVIES])
    }

    @Test
    fun `only the biggest of each kind are kept, the biggest first`() {
        repeat(Fill.MOST + 20) { file("$it.jpg", it + 1) }
        val sizes = fill().biggest.getValue(Stuffing.PICTURES).map { it.amount }
        assertEquals((Fill.MOST + 20L downTo 21L).toList(), sizes)
    }

    @Test
    fun `what is left are the apps, and never less than nothing`() {
        val full = Fill(folder.root, Space(100, 200), sums = mapOf(Stuffing.MOVIES to 30L), bin = 10, isDone = true)
        assertEquals(60L, full.hidden)
        assertEquals(0L, full.copy(isDone = false).hidden)
        assertEquals(0L, full.copy(bin = 90).hidden)
    }

    @Test
    fun `the count shows while it goes on, and Stop ends it`() {
        repeat(1_100) { file("$it.txt", 1) }
        val steps = ArrayList<Fill>()
        fillOf(folder.root, { false }) { steps += it }
        assertEquals(listOf(500, 1_000), steps.map { it.files })
        assertFalse(steps.any { it.isDone })
        assertNull(fillOf(folder.root, { true }))
    }

    @Test
    fun `only the same content is double, and the oldest is the first`() {
        file("new.jpg", 200_000, time = 3_000_000)
        file("x/old.jpg", 200_000, time = 1_000_000)
        file("other.jpg", 200_000, fill = 2)
        file("nearly.jpg", 200_000).also { it.appendBytes(byteArrayOf(1)) }
        file("last.jpg", 200_000).also { last -> last.writeBytes(last.readBytes().also { it[199_999] = 9 }) }
        val twins = twins().single()
        assertEquals(listOf("old.jpg", "new.jpg"), twins.items.map { it.file.name })
        assertEquals(200_000L, twins.waste)
    }

    @Test
    fun `two pairs of one size stay two pairs, and the most waste is first`() {
        listOf<Byte>(1, 2).forEach { fill -> repeat(2) { file("$fill-$it", 150_000, fill) } }
        repeat(3) { file("big$it", 400_000, 5) }
        assertEquals(listOf(800_000L, 150_000L, 150_000L), twins().map { it.waste })
    }

    @Test
    fun `small files are not compared, and a file that is gone is like no other`() {
        repeat(2) { file("s$it", 99) }
        file("a", 200_000)
        val gone = file("b", 200_000)
        val alike = fill().alike
        assertEquals(1, alike.size)
        gone.delete()
        assertEquals(emptyList<Twins>(), twinsOf(alike, { false }))
        assertNull(twinsOf(alike, { true }))
    }

    @Test
    fun `comparing tells how far it is`() {
        repeat(4) { group -> repeat(2) { file("$group-$it", 100_000 + group) } }
        val steps = ArrayList<Float>()
        twinsOf(fill().alike, { false }) { steps += it }
        assertEquals(steps.sorted(), steps)
        assertEquals(1f, steps.last(), 0.001f)
    }
}
