package com.cleanfolder.app.engine

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class ChangerTest {
    @get:Rule val folder = TemporaryFolder()
    private val bench by lazy { Bench(folder.root) }
    private val changer by lazy { Changer(bench.archives, bench.halves, cores = 4) }
    private val new by lazy {
        folder.newFolder("New").apply {
            resolve("song.mp3").writeText("la ".repeat(9_000))
            resolve("b.txt").writeText("a newer one")
        }
    }

    private fun change(
        file: File,
        password: String? = null,
        run: Progress = Run(),
        into: String = "",
        more: List<File> = emptyList(),
        delete: (Entry) -> Boolean = { false },
    ): Made? {
        val contents = bench.archives.open(file, password)
        val without =
            contents.files
                .filter(delete)
                .map { it.index }
                .toSet()
        return changer.change(contents, password, Change(without, more, into), run)
    }

    /** What is packed as a whole can only be made anew. */
    private val changeable = Format.entries.filter { it.packer == null }

    @Test
    fun `files are added and deleted in each format, open and locked, and the rest stays the same`() {
        val ways = listOf(null to false, "secret" to false, "secret" to true)
        changeable.flatMap { format -> ways.map { format to it } }.forEach { (format, way) ->
            val (password, hides) = way
            if (password != null && !format.canLock || hides && format != Format.SEVEN_ZIP) return@forEach
            val name = "$format $password $hides"
            val file = bench.make(format, password, hides)
            val before = bench.inside(file, password)
            val made = change(file, password, more = listOf(new), into = "Trip") { it.way == "Trip/photo.jpg" }
            assertEquals(name, 5, made?.count)
            val after = bench.inside(file, password)
            val added = new.listFiles().orEmpty().associate { "Trip/New/${it.name}" to it.readBytes().toList() }
            assertEquals(name, before - "Trip/photo.jpg" + added, after)
            if (password != null) assertEquals(name, hides, asksToOpen(file))
            if (password != null &&
                !hides
            ) {
                assertTrue(
                    name,
                    bench.archives
                        .open(file)
                        .files
                        .all { it.isLocked || it.size == 0L },
                )
            }
            file.delete()
        }
        bench.nothingIsHalf()
    }

    private fun asksToOpen(file: File) =
        try {
            bench.archives.open(file)
            false
        } catch (_: Problem.NeedsPassword) {
            true
        }

    @Test
    fun `a new file takes the place of an old one with its name`() {
        val file = bench.make(Format.ZIP)
        change(file, more = listOf(new.resolve("b.txt")), into = "Trip/Day 2")
        val after = bench.inside(file)
        assertEquals("a newer one", after.getValue("Trip/Day 2/b.txt").toByteArray().decodeToString())
        assertEquals(4, after.size)
    }

    @Test
    fun `a folder goes with its last file, and not before`() {
        val file = bench.make(Format.SEVEN_ZIP)
        change(file) { it.way == "Trip/Day 2/b.txt" }
        assertTrue(
            bench.archives
                .open(file)
                .entries
                .any { it.way == "Trip/Day 2" },
        )
        change(file) { it.way.startsWith("Trip/Day 2/") }
        assertFalse(
            bench.archives
                .open(file)
                .entries
                .any { it.way == "Trip/Day 2" },
        )
        assertEquals(setOf("Trip/photo.jpg", "Trip/nothing.txt"), bench.inside(file).keys)
    }

    @Test
    fun `the last file can go too`() {
        changeable.forEach { format ->
            val file = bench.make(format)
            assertEquals(0, change(file) { true }?.count)
            assertEquals(
                "$format",
                0,
                bench.archives
                    .open(file)
                    .files.size,
            )
        }
    }

    @Test
    fun `Stop at any moment, a wrong password and a broken archive leave it untouched`() {
        val file = bench.make(Format.ZIP, "secret")
        val before = file.readBytes()
        listOf(
            0f,
            0.3f,
            0.75f,
            0.9f,
        ).forEach { assertNull(change(file, "secret", Run(stopAt = it), more = listOf(new))) }
        assertThrows(Problem.NeedsPassword::class.java) { change(file, more = listOf(new)) }
        assertThrows(Problem.WrongPassword::class.java) { change(file, "wrong", more = listOf(new)) }
        assertArrayEquals(before, file.readBytes())
        val broken = bench.make(Format.TAR, level = Level.NONE)
        val zip = bench.phone.zip("a.zip", "a.bin" to ByteArray(90_000) { (it * it).toByte() }, "b.txt" to ByteArray(9))
        zip.damage(100)
        val bad = zip.readBytes()
        assertThrows(Problem.NotMade::class.java) { change(zip) { it.path == "b.txt" } }
        assertArrayEquals(bad, zip.readBytes())
        assertNotNull(broken)
        bench.nothingIsHalf()
    }

    @Test
    fun `someone else changed it meanwhile, so it is not replaced`() {
        val file = bench.make(Format.ZIP)
        val run = Run { if (it > 0.71f) file.writeText("another one") }
        assertThrows(Problem.Changed::class.java) { change(file, run = run, more = listOf(new)) }
        assertEquals("another one", file.readText())
    }

    @Test
    fun `only a whole ZIP, 7z or TAR can be changed in its place`() {
        fun can(file: File) = bench.archives.open(file, PASSWORD).format
        changeable.forEach { assertEquals(it, can(bench.make(it))) }
        (Format.entries - changeable).forEach { assertNull(can(bench.make(it))) }
        assertNull(can(bench.phone.sample("rar5.rar")))
        assertNull(can(bench.phone.gzip(bench.make(Format.TAR))))
        assertNull(can(bench.make(Format.SEVEN_ZIP, partSize = 100_000)))
        assertThrows(Problem.CannotWrite::class.java) { change(bench.phone.sample("rar5.rar")) }
    }
}
