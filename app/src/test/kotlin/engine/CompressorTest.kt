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
import kotlin.random.Random

/** Makes archives with the real engine, opens them again, and compares. */
class CompressorTest {
    @get:Rule val folder = TemporaryFolder()
    private val phone by lazy { folder.newFolder("phone") }
    private val list by lazy { folder.root.resolve("halves") }
    private val halves by lazy { Halves(list) }
    private val archives by lazy { Archives(folder.root.resolve("inner")) }
    private val compressor by lazy { Compressor(archives, halves, cores = 4) }

    private val trip by lazy {
        phone.resolve("Trip").apply {
            resolve("Day 2/empty").mkdirs()
            resolve("photo.jpg").writeBytes(Random(1).nextBytes(300_000))
            resolve("Day 2/\u05D9\u05D5\u05DD.txt").writeText("sea ".repeat(50_000))
            resolve(".hidden").writeText("also mine")
            resolve("nothing.txt").writeText("")
            resolve("photo.jpg").setLastModified(1_700_000_000_000)
        }
    }

    /** Stops as soon as [stopAt] is reached, and does [onStep] on the way. */
    private class Steps(
        private val stopAt: Float = 2f,
        private val onStep: (Float) -> Unit = {},
    ) : Progress {
        val parts = ArrayList<Float>()
        override val isStopped get() = parts.lastOrNull()?.let { it >= stopAt } ?: false

        override fun onProgress(
            part: Float,
            reached: Int,
        ) {
            synchronized(parts) { parts += part }
            onStep(part)
        }
    }

    private fun make(
        recipe: Recipe,
        progress: Progress = Steps(),
    ) = compressor.compress(recipe, progress)

    private fun recipe(
        format: Format,
        level: Level = Level.NORMAL,
        password: String? = null,
        hidesNames: Boolean = false,
        partSize: Long? = null,
        deletesSources: Boolean = false,
    ) = Recipe(
        listOf(trip),
        phone.resolve("Trip.${format.ending}"),
        format,
        level,
        password,
        hidesNames,
        partSize,
        deletesSources,
    )

    private fun File.all() =
        walk().associate {
            it.relativeTo(this).path to
                if (it.isFile) it.readBytes().toList() else null
        }

    private fun out(
        file: File,
        password: String? = null,
    ): File {
        val target = folder.newFolder()
        extract(file, password, target)
        return target.resolve("Trip")
    }

    private fun extract(
        file: File,
        password: String?,
        target: File,
    ): Outcome {
        val contents = archives.open(file, password)
        val quiet =
            object : Watcher, Progress by Steps() {
                override fun sameName(file: File) = error("asked for a name")
            }
        return Extractor(archives, halves).extract(Order(contents, contents.entries, target, password), quiet)
    }

    private fun nothingIsLeft() = assertFalse(phone.walk().any { Halves.isHalf(it.name) } || list.length() > 0)

    @Test
    fun `each format and level gives back the same files`() {
        val before = trip.all()
        Format.entries.forEach { format ->
            Level.entries.forEach { level ->
                val made = checkNotNull(make(recipe(format, level)))
                assertEquals(4, made.count)
                val back = out(made.files.single())
                assertEquals("$format $level", before, back.all())
                assertEquals(1_700_000_000_000, back.resolve("photo.jpg").lastModified())
                made.files.single().delete()
            }
        }
        nothingIsLeft()
    }

    @Test
    fun `a password locks a zip and a 7z, and a 7z hides the names too`() {
        val zip = checkNotNull(make(recipe(Format.ZIP, password = "Key 7!"))).files.single()
        assertTrue(archives.open(zip).isLocked)
        assertEquals(trip.all(), out(zip, "Key 7!").all())
        assertTrue(Format.ZIP.takes("Key 7!") && Format.SEVEN_ZIP.takes("\u05D0"))
        assertFalse(Format.ZIP.takes("\u05D0"))
        val open = checkNotNull(make(recipe(Format.SEVEN_ZIP, password = "p"))).files.single()
        assertTrue(archives.open(open).isLocked)
        assertThrows(Problem.WrongPassword::class.java) { out(open, "wrong") }
        open.delete()
        val hidden = checkNotNull(make(recipe(Format.SEVEN_ZIP, password = "\u05D0", hidesNames = true))).files.single()
        assertThrows(Problem.NeedsPassword::class.java) { archives.open(hidden) }
        assertEquals(trip.all(), out(hidden, "\u05D0").all())
    }

    @Test
    fun `a broken block names every file that is lost`() {
        val file = checkNotNull(make(recipe(Format.SEVEN_ZIP))).files.single()
        val data = file.readBytes()
        (32..64).forEach { data[it] = 77 }
        file.writeBytes(data)
        val outcome = extract(file, null, folder.newFolder())
        assertEquals(4, outcome.files + outcome.broken.size)
        assertTrue(outcome.broken.size >= 2)
    }

    @Test
    fun `it is split into parts of the chosen size`() {
        Format.entries.forEach { format ->
            val made = checkNotNull(make(recipe(format, partSize = 100_000)))
            val sizes = made.files.map { it.length() }
            assertTrue(sizes.size >= 3)
            assertTrue(sizes.dropLast(1).all { it == 100_000L } && sizes.last() in 1..100_000)
            assertEquals("Trip.${format.ending}.001", made.files.first().name)
            assertEquals(trip.all(), out(made.files.first()).all())
        }
        nothingIsLeft()
    }

    @Test
    fun `one part is an archive as usual`() =
        assertEquals(listOf("Trip.zip"), make(recipe(Format.ZIP, partSize = 9_000_000))?.files?.map { it.name })

    @Test
    fun `an archive that is there is never replaced`() {
        phone.resolve("Trip.zip").writeText("mine")
        assertEquals("Trip (2).zip", make(recipe(Format.ZIP))?.files?.single()?.name)
        assertEquals("mine", phone.resolve("Trip.zip").readText())
        phone.resolve("Trip.7z.001").writeText("mine")
        assertEquals("Trip (2).7z", make(recipe(Format.SEVEN_ZIP))?.files?.single()?.name)
    }

    @Test
    fun `Stop leaves nothing new and nothing gone`() {
        trip.resolve("big").writeBytes(Random(2).nextBytes(20_000_000))
        val before = phone.all()
        listOf(0.2f, 0.75f).forEach { at ->
            Format.entries.forEach { format ->
                assertNull(make(recipe(format, Level.FAST, partSize = 5_000_000, deletesSources = true), Steps(at)))
                assertEquals(before, phone.all())
            }
        }
        nothingIsLeft()
    }

    @Test
    fun `originals stay, unless they are to be deleted`() {
        val before = trip.all()
        Format.entries.forEach { format ->
            val file = checkNotNull(make(recipe(format, deletesSources = true))).files.single()
            assertFalse(trip.exists())
            val back = out(file)
            assertEquals(before, back.all())
            back.copyRecursively(trip)
        }
        make(recipe(Format.TAR))
        assertTrue(trip.exists())
    }

    @Test
    fun `a file that changes while the archive is checked stays`() {
        val photo = trip.resolve("photo.jpg")
        val change = Steps { if (it >= 0.7f) photo.writeText("new") }
        assertThrows(Problem.NotMade::class.java) { make(recipe(Format.ZIP, deletesSources = true), change) }
        assertEquals("new", photo.readText())
        assertEquals(5, trip.walk().count { it.isFile } + 1)
        assertFalse(phone.resolve("Trip.zip").exists())
    }

    @Test
    fun `a file that becomes shorter meanwhile ends it, with its name`() {
        val big = trip.resolve("big").apply { writeBytes(Random(2).nextBytes(20_000_000)) }
        val cut = Steps { if (it > 0f) big.writeText("short") }
        val problem = assertThrows(Problem.CannotRead::class.java) { make(recipe(Format.ZIP), cut) }
        assertEquals("big", problem.name)
        nothingIsLeft()
    }

    @Test
    fun `the way is told in small steps that never go back`() {
        trip.resolve("big").writeBytes(Random(2).nextBytes(20_000_000))
        val steps = Steps()
        make(recipe(Format.ZIP, Level.FAST, deletesSources = true), steps)
        val ways = steps.parts.zipWithNext { a, b -> b - a }
        assertTrue("Biggest step ${ways.max()}", ways.max() < 0.12f)
        assertTrue("Back by ${ways.min()}", ways.min() > -0.01f)
    }

    @Test
    fun `a folder that is gone or a target that cannot be written says so`() {
        assertThrows(Problem.CannotRead::class.java) {
            make(Recipe(listOf(phone.resolve("gone")), phone.resolve("a.zip"), Format.ZIP))
        }
        assertThrows(Problem.CannotWrite::class.java) {
            make(Recipe(listOf(trip), folder.root.resolve("not there/a.zip"), Format.ZIP))
        }
    }

    @Test
    fun `the phone turns off while compressing, and the next start removes the half archive`() {
        val before = trip.all()
        val half = halves.begin(phone, "Trip.zip").apply { writeText("half") }
        partOf(half, 1).writeText("half")
        partOf(half, 2).writeText("half")
        val next = Halves(list)
        val now = next.begin(phone, "New.zip").apply { writeText("now") }
        assertEquals(listOf("Trip.zip"), next.clean())
        assertEquals(setOf("Trip", now.name), phone.list()?.toSet())
        assertEquals(emptyList<String>(), next.clean())
        assertEquals(before, trip.all())
    }

    @Test
    fun `a list that was changed removes nothing else`() {
        val mine = phone.resolve("mine.txt").apply { writeText("mine") }
        list.writeText("${mine.path}\u0000mine\u0000")
        halves.clean()
        assertTrue(mine.exists())
    }

    @Test
    fun `it counts what is in the chosen files`() {
        assertNotNull(sizeOf(listOf(trip)))
        assertEquals(4, sizeOf(listOf(trip))?.files)
        assertEquals(500_009L + 0, sizeOf(listOf(trip))?.bytes)
        assertNull(sizeOf(listOf(phone.resolve("gone"))))
        assertArrayEquals(ByteArray(0), trip.resolve("nothing.txt").readBytes())
    }
}
