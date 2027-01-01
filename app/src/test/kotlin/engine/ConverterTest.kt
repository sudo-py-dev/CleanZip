package com.cleanfolder.app.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class ConverterTest {
    @get:Rule val folder = TemporaryFolder()
    private val bench by lazy { Bench(folder.root) }
    private val converter by lazy { Converter(bench.extractor, bench.compressor, bench.halves) }

    private fun convert(
        file: File,
        recipe: Recipe,
        password: String? = null,
        run: Run = Run(),
        without: (Entry) -> Boolean = { false },
        more: List<File> = emptyList(),
        into: String = "",
    ): File? {
        val contents = bench.archives.open(file, password)
        val numbers =
            contents.files
                .filter(without)
                .map { it.index }
                .toSet()
        return converter.convert(contents, password, recipe, run, numbers, more, into)?.files?.first()
    }

    private fun recipe(
        format: Format,
        password: String? = null,
    ) = Recipe(emptyList(), bench.phone.resolve("New.${format.ending}"), format, password = password)

    @Test
    fun `each kind becomes each other one, with the same files, and the old one stays`() {
        val rar = bench.phone.sample("rar5-hidden.rar")
        val inRar = bench.inside(rar, PASSWORD)
        assertEquals(9, inRar.size)
        Format.entries.forEach { format ->
            val made = checkNotNull(convert(rar, recipe(format), PASSWORD))
            assertEquals("$format", inRar, bench.inside(made))
            made.delete()
        }
        val run = Run()
        val made = checkNotNull(convert(bench.make(Format.TAR), recipe(Format.SEVEN_ZIP, "new"), run = run))
        assertEquals(bench.inside(bench.make(Format.ZIP)), bench.inside(made, "new"))
        assertTrue(
            bench.archives
                .open(made)
                .entries
                .any { it.way == "Trip/Day 2/empty" },
        )
        assertTrue(rar.exists() && run.parts.zipWithNext().all { (a, b) -> b >= a })
        bench.nothingIsHalf()
    }

    @Test
    fun `a ZIP copy of a RAR has the change`() {
        val rar = bench.phone.sample("rar4.rar")
        val new = folder.root.resolve("smallfile1.bin").apply { writeText("newer") }
        val gone =
            bench.archives
                .open(rar)
                .files
                .first { it.way != "folder/smallfile1.bin" }
                .way
        val made =
            checkNotNull(convert(rar, recipe(Format.ZIP), null, Run(), { it.way == gone }, listOf(new), "folder"))
        val expected = bench.inside(rar) - gone + ("folder/smallfile1.bin" to "newer".toByteArray().toList())
        assertEquals(expected, bench.inside(made))
    }

    @Test
    fun `Stop and broken files leave nothing`() {
        val zip =
            bench.phone.zip(
                "a.zip",
                "a.bin" to ByteArray(900_000) { (it * it).toByte() },
                "b.txt" to ByteArray(9),
            )
        listOf(0f, 0.2f, 0.5f).forEach { assertNull(convert(zip, recipe(Format.SEVEN_ZIP), run = Run(it))) }
        zip.damage(100)
        assertThrows(Problem.HasBroken::class.java) { convert(zip, recipe(Format.SEVEN_ZIP)) }
        assertEquals(listOf("a.zip"), bench.phone.list()?.asList())
    }

    @Test
    fun `a folder with half files that the phone turned off is removed whole`() {
        val half = bench.halves.begin(bench.phone, "New.zip").apply { resolve("a/b").mkdirs() }
        half.resolve("a/b/c.txt").writeText("x")
        assertEquals(listOf("New.zip"), Halves(folder.root.resolve("halves")).clean())
        assertEquals(emptyList<String>(), bench.phone.list()?.asList())
    }
}
