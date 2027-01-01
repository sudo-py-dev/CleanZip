package com.cleanfolder.app.engine

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.nio.file.Files
import kotlin.random.Random

/** Between two folders of the phone, and to a real second storage, as a memory card is one. */
class MoverTest {
    @get:Rule val folder = TemporaryFolder()
    private val from by lazy { folder.newFolder("from") }
    private val near by lazy { folder.newFolder("near") }
    private val card =
        File("/dev/shm")
            .takeIf {
                it.canWrite()
            }?.let { Files.createTempDirectory(it.toPath(), "card").toFile() }
    private val halves by lazy { Halves(folder.root.resolve("halves")) }
    private val mover by lazy { Mover(halves) }

    @After fun clean() {
        card?.deleteRecursively()
    }

    private class Hand(
        private val answer: Answer? = null,
        private val stopAt: Float = 2f,
    ) : Watcher {
        override var isStopped = false // why: the test presses Stop
        val parts = ArrayList<Float>()

        override fun onProgress(
            part: Float,
            reached: Int,
        ) {
            parts += part
            if (part >= stopAt) isStopped = true
        }

        override fun sameName(file: File) = answer ?: error("asked for ${file.name}")
    }

    private fun card(): File {
        assumeTrue(card != null)
        return card ?: error("no second storage")
    }

    private fun file(
        path: String,
        text: String = path,
        base: File = from,
    ) = base.resolve(path).apply {
        parentFile?.mkdirs()
        writeText(text)
        setLastModified(1_700_000_000_000)
    }

    private fun move(
        into: File,
        vararg files: File,
        hand: Hand = Hand(),
        isMove: Boolean = true,
    ) = mover.go(Trip(files.asList(), into, isMove), hand)

    private fun names(folder: File) =
        folder
            .walk()
            .filter {
                it.isFile
            }.map { it.toRelativeString(folder) }
            .sorted()
            .toList()

    @Test
    fun `a folder moves on one storage, and to a card, with all that is in it`() {
        listOf(near, card()).forEach { into ->
            file("Trip/a.txt")
            file("Trip/Day 2/b.txt")
            from.resolve("Trip/Empty").mkdir()
            val arrived = move(into, from.resolve("Trip"))
            assertEquals(2, arrived.files)
            assertEquals(listOf(into.resolve("Trip")), arrived.made)
            assertEquals(listOf("Trip/Day 2/b.txt", "Trip/a.txt"), names(into))
            assertTrue(into.resolve("Trip/Empty").isDirectory)
            assertEquals("Trip/a.txt", into.resolve("Trip/a.txt").readText())
            assertEquals(1_700_000_000_000, into.resolve("Trip/a.txt").lastModified())
            assertEquals(emptyList<String>(), from.list()?.asList())
        }
    }

    @Test
    fun `a copy leaves the original, and one beside it gets a number without a question`() {
        val a = file("a.txt")
        assertEquals(listOf(near.resolve("a.txt")), move(near, a, isMove = false).made)
        assertEquals(listOf(from.resolve("a (2).txt")), move(from, a, isMove = false).made)
        assertEquals(listOf("a (2).txt", "a.txt"), names(from))
    }

    @Test
    fun `a name that is there is replaced, skipped or kept beside it`() {
        listOf(near, card()).forEach { into ->
            Choice.entries.forEach { choice ->
                val a = file("a.txt", "new")
                file("a.txt", "old", into)
                move(into, a, hand = Hand(Answer(choice, false)))
                assertEquals(if (choice == Choice.REPLACE) "new" else "old", into.resolve("a.txt").readText())
                assertEquals(choice == Choice.SKIP, a.exists())
                assertEquals(choice == Choice.KEEP_BOTH, into.resolve("a (2).txt").exists())
                into.listFiles()?.forEach { it.delete() }
            }
        }
    }

    @Test
    fun `two folders with one name become one, and nothing in them is lost`() {
        listOf(near, card()).forEach { into ->
            file("Trip/a.txt", "new")
            file("Trip/b.txt")
            file("Trip/a.txt", "old", into)
            file("Trip/c.txt", base = into)
            val arrived = move(into, from.resolve("Trip"), hand = Hand(Answer(Choice.KEEP_BOTH, true)))
            assertEquals(listOf("Trip/a (2).txt", "Trip/a.txt", "Trip/b.txt", "Trip/c.txt"), names(into))
            assertEquals("old", into.resolve("Trip/a.txt").readText())
            assertFalse(from.resolve("Trip").exists())
            mover.back(arrived.steps, Hand())
            assertEquals(listOf("Trip/a.txt", "Trip/b.txt"), names(from))
            assertEquals(listOf("Trip/a.txt", "Trip/c.txt"), names(into))
        }
    }

    @Test
    fun `a folder does not go into itself, nor a file to where it is`() {
        val trip = file("Trip/a.txt").parentFile ?: error("no folder")
        val deep = trip.resolve("Deep").apply { mkdir() }
        assertThrows(Problem.IntoItself::class.java) { move(deep, trip) }
        assertThrows(Problem.IntoItself::class.java) { move(trip, trip, isMove = false) }
        assertThrows(Problem.SamePlace::class.java) { move(from, trip) }
        assertEquals(listOf("Trip/a.txt"), names(from))
    }

    @Test
    fun `stopped or not, each file is whole in one of the two places, and no half one stays`() {
        val data = Random(1).nextBytes(3_000_000)
        listOf(0.1f, 0.3f, 0.45f, 0.7f, 0.95f).forEach { stop ->
            val into = card().resolve("$stop").apply { mkdir() }
            repeat(3) { from.resolve("$it").writeBytes(data) }
            val hand = Hand(stopAt = stop)
            assertTrue(move(into, from.resolve("0"), from.resolve("1"), from.resolve("2"), hand = hand).isStopped)
            assertEquals(listOf("0", "1", "2"), (names(from) + names(into)).sorted())
            val all = listOf(from, into).flatMap { it.listFiles().orEmpty().asList() }
            all.forEach { assertTrue(data.contentEquals(it.readBytes())) }
            from.listFiles()?.forEach { it.delete() }
        }
    }

    @Test
    fun `the way to a card runs evenly to its end`() {
        repeat(4) { from.resolve("$it").writeBytes(ByteArray(2_000_000)) }
        val hand = Hand()
        move(card(), *from.listFiles().orEmpty(), hand = hand)
        assertEquals(hand.parts.sorted(), hand.parts)
        assertEquals(1f, hand.parts.last(), 0.001f)
        assertTrue(hand.parts.zipWithNext().all { (a, b) -> b - a < 0.1f })
    }

    @Test
    fun `Undo brings all back, also when the old folder is gone`() {
        listOf(near, card()).forEach { into ->
            val work = from.resolve("Work")
            file("Work/Trip/a.txt")
            work.resolve("Trip/Empty").mkdir()
            val b = file("Work/b.txt")
            val arrived = move(into, work.resolve("Trip"), b)
            work.delete()
            val back = mover.back(arrived.steps, Hand())
            assertEquals(emptyList<String>(), back.left)
            assertEquals(listOf("Work/Trip/a.txt", "Work/b.txt"), names(from))
            assertTrue(work.resolve("Trip/Empty").isDirectory)
            assertEquals(emptyList<String>(), into.list()?.asList())
            work.deleteRecursively()
        }
    }

    @Test
    fun `Undo leaves what is gone, and what would write over something new`() {
        val a = file("a.txt")
        val arrived = move(near, a, file("b.txt"), file("c.txt"))
        file("a.txt", "newer")
        near.resolve("b.txt").delete()
        assertEquals(listOf("a.txt", "b.txt"), mover.back(arrived.steps, Hand()).left.sorted())
        assertEquals("newer", a.readText())
        assertEquals(listOf("a.txt"), names(near))
        assertEquals(listOf("a.txt", "c.txt"), names(from))
    }

    @Test
    fun `what is gone by now is named, and the others go`() {
        val arrived = move(near, from.resolve("no.txt"), file("a.txt"))
        assertEquals(listOf("no.txt"), arrived.left)
        assertEquals(listOf("a.txt"), names(near))
    }

    @Test
    fun `too little space is said before anything is written`() {
        val huge = from.resolve("huge")
        java.io.RandomAccessFile(huge, "rw").use { it.setLength(card().usableSpace + 1) }
        assertThrows(Problem.NoSpace::class.java) { move(card(), huge) }
        assertTrue(huge.exists())
        assertEquals(emptyList<String>(), card().list()?.asList())
    }
}
