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

class TesterTest {
    @get:Rule val folder = TemporaryFolder()
    private val bench by lazy { Bench(folder.root) }

    private fun test(
        file: File,
        password: String? = null,
        run: Run = Run(),
    ) = Tester(bench.archives).test(bench.archives.open(file, password), password, run)

    @Test
    fun `whole archives are fine, of WinRAR and our own`() {
        listOf("rar4.rar", "rar5-locked.rar", "rar5-hidden.rar").forEach { name ->
            val tested = checkNotNull(test(bench.phone.sample(name), PASSWORD))
            assertEquals(name, 9, tested.files)
            assertEquals(name, emptyList<String>(), tested.broken)
        }
        Format.entries.forEach { assertEquals(emptyList<String>(), test(bench.make(it))?.broken) }
        val packed = bench.phone.gzip(bench.make(Format.TAR))
        assertEquals(4, test(packed)?.files)
    }

    @Test
    fun `broken files are named, and nothing is written`() {
        val zip = bench.phone.zip("a.zip", "a.bin" to ByteArray(90_000) { (it * it).toByte() }, "b.txt" to ByteArray(9))
        zip.damage(100)
        assertEquals(listOf("a.bin"), test(zip)?.broken)
        val seven = bench.make(Format.SEVEN_ZIP).apply { damage(5_000) }
        assertTrue(checkNotNull(test(seven)).broken.isNotEmpty())
        assertEquals(setOf("a.zip", "Trip.7z"), bench.phone.list()?.toSet())
    }

    @Test
    fun `a wrong password or none is not called broken`() {
        val file = bench.phone.sample("rar4-locked.rar")
        assertThrows(Problem.NeedsPassword::class.java) { test(file) }
        assertThrows(Problem.WrongPassword::class.java) { test(file, "wrong") }
        val zip = bench.make(Format.ZIP, "secret")
        assertThrows(Problem.WrongPassword::class.java) { test(zip, "wrong") }
        assertEquals(4, test(zip, "secret")?.files)
    }

    @Test
    fun `Stop ends it, a missing part is named, and an archive that changed is not mixed up`() {
        assertNull(test(bench.make(Format.ZIP, level = Level.NONE), run = Run(stopAt = 0f)))
        listOf(1, 2, 3, 5).forEach { bench.phone.sample("split.part00$it.rar") }
        assertThrows(Problem.MissingPart::class.java) { test(bench.phone.resolve("split.part001.rar")) }
        val zip = bench.make(Format.TAR)
        val contents = bench.archives.open(zip)
        zip.appendText("x")
        assertThrows(Problem.Changed::class.java) { Tester(bench.archives).test(contents, null, Run()) }
    }

    @Test
    fun `the facts say what it is`() {
        val rar = bench.archives.run { facts(open(bench.phone.sample("rar5-locked.rar")), null) }
        assertEquals("RAR 5", rar.format)
        assertTrue(rar.isLocked)
        assertEquals(9, rar.files)
        val seven = bench.archives.run { facts(open(bench.make(Format.SEVEN_ZIP)), null) }
        assertEquals("7z", seven.format)
        assertTrue(seven.isSolid && seven.methods.any { it.startsWith("LZMA") })
        assertFalse(seven.isLocked)
        assertNull(seven.comment)
        val noted = folder.root.resolve("noted.zip")
        java.util.zip.ZipOutputStream(noted.outputStream()).use {
            it.setComment(" from the sea ")
            it.putNextEntry(java.util.zip.ZipEntry("a"))
        }
        assertEquals("from the sea", bench.archives.run { facts(open(noted), null) }.comment)
        val packed = bench.phone.gzip(bench.make(Format.TAR))
        assertEquals("TAR, GZ", bench.archives.run { facts(open(packed), null) }.format)
    }
}
