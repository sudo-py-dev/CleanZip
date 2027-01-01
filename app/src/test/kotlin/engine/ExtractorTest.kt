package com.cleanfolder.app.engine

import net.sf.sevenzipjbinding.ArchiveFormat
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import kotlin.random.Random

private class Watch(
    private val stopAt: Float = 2f,
    private val answer: Answer = Answer(Choice.SKIP, false),
) : Watcher {
    override var isStopped = false // why: the test presses Stop
    val parts = ArrayList<Float>()
    val asked = ArrayList<String>()

    override fun onProgress(
        part: Float,
        reached: Int,
    ) {
        parts += part
        if (part >= stopAt) isStopped = true
    }

    override fun sameName(file: File): Answer {
        asked += file.name
        return answer
    }
}

class ExtractorTest {
    @get:Rule val folder = TemporaryFolder()
    private val root get() = folder.root
    private val archives by lazy { Archives(root.resolve("inner")) }
    private val halves by lazy { Halves(root.resolve("halves")) }
    private val target get() = root.resolve("Trip")

    private fun extract(
        file: File,
        password: String? = null,
        watch: Watch = Watch(),
        manner: Manner = Manner(),
        choose: (Entry) -> Boolean = { true },
    ): Outcome {
        val contents = archives.open(file, password)
        return Extractor(
            archives,
            halves,
        ).extract(Order(contents, contents.entries.filter(choose), target, password, manner), watch)
    }

    /** Every file below a folder, half ones and hidden ones too. */
    private fun File.tree() =
        walk()
            .filter { it.isFile }
            .map { it.relativeTo(this).path }
            .toSortedSet()
            .toList()

    @Test
    fun `everything from RAR, old and new, open and locked, comes out right`() {
        listOf("rar4", "rar5", "rar4-locked", "rar5-locked", "rar4-hidden", "rar5-hidden").forEach { name ->
            val outcome = extract(root.sample("$name.rar"), PASSWORD)
            assertEquals(name, 9, outcome.files)
            assertEquals(name, 1_690L, target.walk().filter { it.isFile }.sumOf { it.length() })
            assertEquals(name, 1, target.resolve("folder/smallfile1.bin").length())
            target.deleteRecursively()
        }
    }

    @Test
    fun `a split RAR comes out whole`() {
        val parts = (1..5).map { root.sample("split.part00$it.rar") }
        val outcome = extract(parts.first())
        assertEquals(emptyList<String>(), outcome.broken)
        assertEquals(23_646L, outcome.bytes)
    }

    @Test
    fun `a missing part is named`() {
        val parts = (1..5).map { root.sample("split.part00$it.rar") }
        parts[2].delete()
        val problem = assertThrows(Problem.MissingPart::class.java) { extract(parts.first()) }
        assertEquals("split.part003.rar", problem.name)
    }

    @Test
    fun `without the password it asks, and a wrong one leaves nothing behind`() {
        listOf("rar4-locked.rar", "rar5-locked.rar").forEach { name ->
            val file = root.sample(name)
            assertThrows(name, Problem.NeedsPassword::class.java) { extract(file) }
            assertThrows(name, Problem.WrongPassword::class.java) { extract(file, "wrong") }
            assertFalse(name, target.exists())
        }
    }

    @Test
    fun `only the chosen files come out`() {
        extract(root.zip("a.zip", "a.txt" to ByteArray(3), "b.txt" to ByteArray(4))) { it.path == "b.txt" }
        assertEquals(listOf("b.txt"), target.tree())
    }

    @Test
    fun `Stop keeps finished files and removes the half one`() {
        val files = Array(8) { "$it.bin" to Random(it).nextBytes(2_000_000) }
        val outcome = extract(root.zip("a.zip", *files), watch = Watch(stopAt = 0.5f))
        assertTrue(outcome.isStopped)
        val left = target.listFiles().orEmpty()
        assertTrue("some are finished: ${left.size}", left.size in 2..6)
        left.forEach { assertEquals(it.name, 2_000_000L, it.length()) }
    }

    @Test
    fun `Stop at the start leaves no empty folder`() {
        extract(root.zip("a.zip", "x/a.bin" to ByteArray(9)), watch = Watch(stopAt = 0f))
        assertFalse(target.exists())
    }

    @Test
    fun `the same name asks once when the answer is for all`() {
        val file = root.zip("a.zip", "a.txt" to "new".toByteArray(), "b.txt" to "new".toByteArray())

        fun with(
            choice: Choice,
            isForAll: Boolean,
        ): Pair<Watch, List<String>> {
            target.mkdirs()
            listOf("a.txt", "b.txt").forEach { target.resolve(it).writeText("old") }
            val watch = Watch(answer = Answer(choice, isForAll))
            extract(file, watch = watch)
            val now = target.tree().map { "$it ${target.resolve(it).readText()}" }
            target.deleteRecursively()
            return watch to now
        }
        with(Choice.SKIP, false).let { (watch, now) ->
            assertEquals(listOf("a.txt", "b.txt"), watch.asked)
            assertEquals(listOf("a.txt old", "b.txt old"), now)
        }
        with(Choice.REPLACE, true).let { (watch, now) ->
            assertEquals(listOf("a.txt"), watch.asked)
            assertEquals(listOf("a.txt new", "b.txt new"), now)
        }
        with(Choice.KEEP_BOTH, true).let { (_, now) ->
            assertEquals(listOf("a (2).txt new", "a.txt old", "b (2).txt new", "b.txt old"), now)
        }
    }

    @Test
    fun `a file that wants to go outside the folder is refused`() {
        val bad = arrayOf("../evil.txt", "a/../../evil.txt", "..\\evil.txt")
        val outcome =
            extract(
                root.zip(
                    "a.zip",
                    *bad.map { it to ByteArray(1) }.toTypedArray(),
                    "good.txt" to ByteArray(1),
                ),
            )
        assertEquals(3, outcome.refused.size)
        assertEquals(listOf("good.txt"), target.tree())
        assertFalse(root.resolve("evil.txt").exists())
    }

    @Test
    fun `a way from the root of the phone stays inside the folder`() {
        extract(root.zip("a.zip", "/data/x.txt" to ByteArray(1)))
        assertEquals(listOf("data/x.txt"), target.tree())
    }

    @Test
    fun `a broken file is told, the others come out`() {
        val file = root.zip("a.zip", "a.bin" to Random(1).nextBytes(5_000), "b.bin" to Random(2).nextBytes(5_000))
        file.writeBytes(file.readBytes().also { it[200] = (it[200] + 1).toByte() })
        val outcome = extract(file)
        assertEquals(listOf("a.bin"), outcome.broken)
        assertEquals(listOf("b.bin"), target.tree())
    }

    @Test
    fun `what can be read of a broken file is kept when a person wants it`() {
        val data = Random(1).nextBytes(5_000)
        val file = root.zip("a.zip", "a.bin" to data, "b.bin" to Random(2).nextBytes(5_000))
        file.writeBytes(file.readBytes().also { it[200] = (it[200] + 1).toByte() })
        val outcome = extract(file, manner = Manner(keepsBroken = true))
        assertEquals(listOf("a.bin"), outcome.broken)
        assertEquals(listOf("a.bin", "b.bin"), target.tree())
        assertEquals(5_000, target.resolve("a.bin").length())
    }

    @Test
    fun `without folders all files lie side by side, and none is lost`() {
        val file = root.zip("a.zip", "x/a.txt" to ByteArray(1), "y/z/a.txt" to ByteArray(2), "../b.txt" to ByteArray(3))
        val outcome = extract(file, manner = Manner(Choice.REPLACE, isFlat = true))
        assertEquals(listOf("a (2).txt", "a.txt"), target.tree())
        assertEquals(1, outcome.refused.size)
        assertFalse(root.resolve("b.txt").exists())
    }

    @Test
    fun `with an answer from the page nobody is asked`() {
        val file = root.zip("a.zip", "a.txt" to "new".toByteArray())
        listOf(Choice.SKIP to "old", Choice.REPLACE to "new").forEach { (choice, text) ->
            target.mkdirs()
            target.resolve("a.txt").writeText("old")
            val watch = Watch()
            extract(file, watch = watch, manner = Manner(choice))
            assertEquals(emptyList<String>(), watch.asked)
            assertEquals(text, target.resolve("a.txt").readText())
        }
    }

    @Test
    fun `an archive with one folder of its own name does not become Trip in Trip`() {
        extract(root.zip("Trip.zip", "Trip/a.txt" to ByteArray(1), "Trip/b/c.txt" to ByteArray(1)))
        assertEquals(listOf("a.txt", "b/c.txt"), target.tree())
    }

    @Test
    fun `names that a memory card refuses are changed, and long ones are cut`() {
        val long = "\u05D0".repeat(300) + ".txt"
        extract(root.zip("a.zip", "a:b?.txt" to ByteArray(1), long to ByteArray(1)))
        val names = target.tree()
        assertTrue("$names", names.contains("a_b_.txt"))
        assertTrue(
            "$names",
            names.any { it.startsWith("\u05D0") && it.endsWith(".txt") && it.toByteArray().size <= 200 },
        )
    }

    @Test
    fun `too little space is known before it starts`() {
        val contents = archives.open(root.zip("a.zip", "a.txt" to ByteArray(1)))
        val huge = Entry(0, "a.txt", false, Long.MAX_VALUE, null, false)
        val problem =
            assertThrows(Problem.NoSpace::class.java) {
                Extractor(archives, halves).extract(Order(contents, listOf(huge), target, null), Watch())
            }
        assertEquals(Long.MAX_VALUE - root.usableSpace, problem.missing.coerceAtMost(Long.MAX_VALUE), 1e12.toLong())
        assertFalse(target.exists())
    }

    private fun assertEquals(
        wanted: Long,
        found: Long,
        near: Long,
    ) = assertTrue("$found is not near $wanted", kotlin.math.abs(wanted - found) < near)

    @Test
    fun `the work tells small steps that never go back`() {
        val watch = Watch()
        extract(root.zip("a.zip", "a.bin" to Random(1).nextBytes(20_000_000)), watch = watch)
        assertTrue("${watch.parts.size} steps", watch.parts.size > 20)
        assertTrue(watch.parts.zipWithNext().all { (a, b) -> b >= a })
        assertTrue("last: ${watch.parts.last()}", watch.parts.last() > 0.9f)
    }

    @Test
    fun `what goes in comes out, in all formats`() {
        val data = Random(3).nextBytes(100_000)
        listOf("a.7z" to ArchiveFormat.SEVEN_ZIP, "a.tar" to ArchiveFormat.TAR).forEach { (name, format) ->
            extract(root.archive(name, format, "x/a.bin" to data))
            assertArrayEquals(name, data, target.resolve("x/a.bin").readBytes())
            target.deleteRecursively()
        }
        extract(root.gzip(root.resolve("b.bin").apply { writeBytes(data) }))
        assertArrayEquals(
            data,
            target
                .listFiles()
                .orEmpty()
                .single()
                .readBytes(),
        )
    }
}
