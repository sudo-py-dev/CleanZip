package com.cleanfolder.app.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.time.ZoneOffset

/** Many files get one name with a number, all of them or none. */
class NewNamesTest {
    @get:Rule val folder = TemporaryFolder()
    private val day = 86_400_000L

    /** Each holds its first name, so it can be found again. */
    private fun file(
        name: String,
        time: Long = 1_700_000_000_000,
    ) = folder.root.resolve(name).apply {
        writeText(name)
        setLastModified(time)
    }

    private fun names(
        files: List<File>,
        bare: String = "Trip",
        numbering: Numbering = Numbering.PLAIN,
    ) = newNames(files, bare, numbering, ZoneOffset.UTC)

    private fun new(
        files: List<File>,
        numbering: Numbering,
    ) = names(files, numbering = numbering).map { it.from.name to it.to.name }

    private fun inFolder() =
        folder.root
            .listFiles()
            .orEmpty()
            .associate { it.name to it.readText() }

    @Test
    fun `the oldest is number 1, and each keeps its ending`() {
        val files = listOf(file("new.JPG", 1_700_000_000_000 + day), file("b.tar.gz"), file("a.mp4"))
        assertEquals(
            listOf("a.mp4" to "Trip 1.mp4", "b.tar.gz" to "Trip 2.tar.gz", "new.JPG" to "Trip 3.JPG"),
            new(files, Numbering.PLAIN),
        )
        assertEquals("Trip 01.mp4", new(files, Numbering.PADDED).first().second)
        assertEquals(
            listOf("Trip 2023-11-14.mp4", "Trip 2023-11-14.tar.gz", "Trip 2023-11-15.JPG"),
            new(files, Numbering.DATE).map { it.second },
        )
    }

    @Test
    fun `two of one day get a number, and a hundred files get three digits`() {
        val files = List(100) { file("$it.jpg") }
        val dates = new(files, Numbering.DATE).map { it.second }
        assertEquals(listOf("Trip 2023-11-14.jpg", "Trip 2023-11-14 (2).jpg"), dates.take(2))
        assertEquals(100, dates.toSet().size)
        assertEquals("Trip 001.jpg", new(files, Numbering.PADDED).first().second)
    }

    @Test
    fun `without a name nothing changes`() {
        val names = names(listOf(file("a.jpg")), " ")
        assertEquals(names.single().from, names.single().to)
    }

    @Test
    fun `a taken or impossible name is said, and nothing starts`() {
        val files = listOf(file("a.jpg"), file("b.jpg"))
        file("Trip 2.jpg")
        val names = names(files)
        assertEquals(listOf(null, "NameTaken"), names.map { it.problem?.javaClass?.simpleName })
        assertThrows(Problem.NameTaken::class.java) { renameAll(names) }
        assertEquals(setOf("a.jpg", "b.jpg", "Trip 2.jpg"), inFolder().keys)
        assertTrue(names(files, "a/b").all { it.problem is Problem.BadName })
    }

    @Test
    fun `names among the chosen files are free, also when they stand in a circle`() {
        val first = file("Trip 2.jpg", 1_700_000_000_000)
        val second = file("Trip 1.jpg", 1_700_000_000_000 + day)
        val third = file("Trip 4.jpg", 1_700_000_000_000 + 2 * day)
        val fourth = file("x.jpg", 1_700_000_000_000 + 3 * day)
        renameAll(names(listOf(first, second, third, fourth)))
        val expected =
            mapOf(
                "Trip 1.jpg" to "Trip 2.jpg",
                "Trip 2.jpg" to "Trip 1.jpg",
                "Trip 3.jpg" to "Trip 4.jpg",
                "Trip 4.jpg" to "x.jpg",
            )
        assertEquals(expected, inFolder())
    }

    @Test
    fun `when one fails, all get their old names back`() {
        val files = List(3) { file("$it.jpg") }
        val names = names(files)
        files[2].delete()
        assertThrows(Problem.CannotWrite::class.java) { renameAll(names) }
        assertEquals(mapOf("0.jpg" to "0.jpg", "1.jpg" to "1.jpg"), inFolder())
    }

    @Test
    fun `what came between the look and the press is not written over`() {
        val names = names(listOf(file("a.jpg"), file("b.jpg")))
        file("Trip 2.jpg")
        assertThrows(Problem.CannotWrite::class.java) { renameAll(names) }
        assertEquals(mapOf("a.jpg" to "a.jpg", "b.jpg" to "b.jpg", "Trip 2.jpg" to "Trip 2.jpg"), inFolder())
    }
}
