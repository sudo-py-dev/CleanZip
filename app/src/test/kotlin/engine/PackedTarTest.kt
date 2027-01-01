package com.cleanfolder.app.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.random.Random

/** TAR.GZ and TAR.XZ, which are made in two steps. */
class PackedTarTest {
    @get:Rule val folder = TemporaryFolder()
    private val bench by lazy { Bench(folder.root) }
    private val packed = Format.entries.filter { it.packer != null }

    private fun recipe(
        format: Format,
        deletesSources: Boolean = false,
        partSize: Long? = null,
    ) = Recipe(
        listOf(bench.trip),
        bench.phone.resolve("Trip.${format.ending}"),
        format,
        partSize = partSize,
        deletesSources = deletesSources,
    )

    private fun run(vararg words: String): String {
        val process = ProcessBuilder(*words).redirectErrorStream(true).start()
        val said = process.inputStream.bufferedReader().readText()
        assertEquals(said, 0, process.waitFor())
        return said
    }

    @Test
    fun `other programs open them, and they are smaller than a TAR`() {
        val tar = bench.make(Format.TAR).length()
        val before = with(bench) { trip.all() }
        packed.forEach { format ->
            val file = bench.make(format)
            assertTrue(file.length() < tar * 0.7)
            run(if (format == Format.TAR_GZ) "gzip" else "xz", "-t", file.path)
            val out = folder.newFolder()
            run("tar", "-xf", file.path, "-C", out.path)
            assertEquals("$format", before, with(bench) { out.resolve("Trip").all() })
        }
    }

    @Test
    fun `it is one even way over both steps, and all files are counted to the end`() {
        bench.trip.resolve("big").writeBytes(Random(2).nextBytes(20_000_000))
        packed.forEach { format ->
            val run = Run()
            bench.compressor.compress(recipe(format, deletesSources = false), run)
            val ways = run.parts.zipWithNext { a, b -> b - a }
            assertTrue("$format, biggest step ${ways.max()}", ways.max() < 0.25f)
            assertTrue("$format, back by ${ways.min()}", ways.min() > -0.01f)
            assertEquals(1f, run.parts.last(), 0.01f)
        }
    }

    @Test
    fun `Stop in each step removes both, and the originals stay`() {
        bench.trip.resolve("big").writeBytes(Random(2).nextBytes(20_000_000))
        val before = with(bench) { trip.all() }.mapValues { it.value.hashCode() }
        packed.forEach { format ->
            listOf(0.05f, 0.5f, 0.75f, 0.9f).forEach { at ->
                assertNull("$format $at", bench.compressor.compress(recipe(format, deletesSources = true), Run(at)))
                assertEquals("$format $at", emptyList<String>(), bench.phone.list()?.asList())
            }
        }
        assertEquals(before, with(bench) { trip.all() }.mapValues { it.value.hashCode() })
    }

    @Test
    fun `originals go only when it unpacks to exactly this TAR`() {
        bench.trip.resolve("big").writeBytes(Random(2).nextBytes(20_000_000))
        packed.forEach { format ->
            val target = bench.phone.resolve("Trip.${format.ending}")
            val isHarmed = AtomicBoolean()
            val harm =
                Run {
                    if (target.isFile && isHarmed.compareAndSet(false, true)) target.damage(target.length() * 9 / 10)
                }
            assertThrows("$format", Problem.NotMade::class.java) {
                bench.compressor.compress(recipe(format, deletesSources = true), harm)
            }
            assertEquals(5, bench.trip.walk().count { it.isFile })
            assertFalse(target.exists())
            bench.nothingIsHalf()
        }
    }

    @Test
    fun `files that become very small are no bomb while they are checked`() {
        val careful = Compressor(Archives(folder.root.resolve("inner2"), freely = 1_000), bench.halves, cores = 4)
        bench.trip.deleteRecursively()
        bench.trip.mkdirs()
        bench.trip.resolve("zeros").writeBytes(ByteArray(30_000_000))
        val made = careful.compress(recipe(Format.TAR_XZ, deletesSources = true), Run())
        assertTrue(checkNotNull(made).weight < 300_000)
        assertFalse(bench.trip.exists())
        assertFalse(folder.root.resolve("inner2").exists())
    }

    @Test
    fun `cut into parts it opens from the first one, and names a part that is missing`() {
        val before = with(bench) { trip.all() }.mapKeys { "Trip/${it.key}" }
        packed.forEach { format ->
            val made = checkNotNull(bench.compressor.compress(recipe(format, partSize = 50_000), Run()))
            val first = made.files.first()
            assertEquals("Trip.${format.ending}.001", first.name)
            assertEquals(before, bench.inside(first))
            val contents = bench.archives.open(first)
            assertFalse(contents.isOneFile)
            val facts = bench.archives.facts(contents, null)
            assertEquals(format.title.replace(".", ", "), facts.format)
            assertEquals(made.weight, facts.weight)
            bench.archives.forget(first)
            made.files[1].delete()
            assertThrows(Problem.MissingPart::class.java) { bench.archives.open(first) }
            assertEquals(
                emptyList<String>(),
                folder.root
                    .resolve("inner")
                    .list()
                    ?.asList(),
            )
        }
    }

    @Test
    fun `a name that is taken, new or too long keeps the whole ending`() {
        val first = bench.make(Format.TAR_GZ)
        assertEquals("Trip (2).tar.gz", bench.make(Format.TAR_GZ).name)
        assertEquals("Sea.tar.gz", rename(first, "Sea").name)
        assertTrue(SafeName.of("a".repeat(300) + ".tar.xz").endsWith("a.tar.xz"))
        assertEquals("Notes.txt (2).gz", free("Notes.txt.gz"))
    }

    private fun free(name: String) = SafeName.free(File(folder.root, name).apply { writeText("") }).name

    @Test
    fun `it offers only what makes a difference`() {
        assertEquals(emptyList<Level>(), Format.TAR.levels)
        packed.forEach { assertEquals(listOf(Level.FAST, Level.NORMAL, Level.SMALLEST), it.levels) }
        packed.forEach { assertFalse(it.canLock) }
        assertEquals(listOf("ZIP", "7z", "TAR", "TAR.GZ", "TAR.XZ"), Format.entries.map { it.title })
    }
}
