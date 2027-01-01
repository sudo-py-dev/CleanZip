package com.cleanfolder.app.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

/** What is deleted waits 7 days, and goes back to where it was. */
class BinTest {
    @get:Rule val folder = TemporaryFolder()
    private val phone by lazy { folder.newFolder("0") }
    private val card by lazy { folder.newFolder("1A2B-3C4D") }
    private var now = 1_800_000_000_000 // why: the test lets the days go by
    private val bin by lazy { Bin({ listOf(phone, card) }) { now } }

    private object Going : Progress {
        override val isStopped = false

        override fun onProgress(
            part: Float,
            reached: Int,
        ) = Unit
    }

    private fun file(
        path: String,
        base: File = phone,
        text: String = path,
    ) = base.resolve(path).apply {
        parentFile?.mkdirs()
        writeText(text)
    }

    private fun put(vararg files: File) = bin.put(files.asList(), Going)

    private fun files(base: File) =
        base
            .walk()
            .filter { it.isFile && it.name != ".nomedia" }
            .map { it.toRelativeString(base) }
            .sorted()
            .toList()

    @Test
    fun `files and folders wait on their own storage, and go back to where they were`() {
        val a = file("Download/a.txt")
        file("Download/Trip/Day 2/b.txt")
        val c = file("c.txt", card)
        val trip = phone.resolve("Download/Trip")
        assertEquals(3, put(a, trip, c).files)
        assertEquals(emptyList<String>(), phone.resolve("Download").list()?.asList())
        assertTrue(card.resolve(".CleanFolder/.nomedia").exists())
        assertEquals(setOf(a, trip, c), bin.all().map { it.home }.toSet())
        assertEquals(listOf(true), bin.all().filter { it.isFolder }.map { it.home == trip })
        phone.resolve("Download").delete()
        assertEquals(emptyList<String>(), bin.back(bin.all(), Going).left)
        assertEquals(listOf("Download/Trip/Day 2/b.txt", "Download/a.txt"), files(phone))
        assertEquals("Download/a.txt", a.readText())
        assertEquals(listOf("c.txt"), files(card))
        assertEquals(listOf(".nomedia"), card.resolve(".CleanFolder").list()?.asList())
    }

    @Test
    fun `a taken name keeps both, and the same name can wait twice`() {
        val a = file("a.txt", text = "first")
        put(a)
        file("a.txt", text = "second")
        put(a)
        file("a.txt", text = "third")
        bin.back(bin.all(), Going)
        assertEquals(listOf("a (2).txt", "a (3).txt", "a.txt"), files(phone))
        assertEquals("third", a.readText())
    }

    @Test
    fun `it waits 7 days and not one less, and says how many are left`() {
        put(file("a.txt"))
        val day = 86_400_000L
        val left =
            (0..6).map {
                bin.clean()
                bin
                    .all()
                    .single()
                    .daysLeft
                    .also { now += day }
            }
        assertEquals(listOf(7, 6, 5, 4, 3, 2, 1), left)
        now -= 1
        bin.clean()
        assertEquals(1, bin.all().size)
        now += 1
        bin.clean()
        assertEquals(emptyList<Binned>(), bin.all())
        assertEquals(emptyList<String>(), files(phone))
    }

    @Test
    fun `what came by a clock that was ahead waits 7 days from now`() {
        now += 400 * 86_400_000L
        put(file("a.txt"))
        now -= 400 * 86_400_000L
        assertEquals(7, bin.all().single().daysLeft)
        bin.clean()
        now += 3 * 86_400_000L
        assertEquals(4, bin.all().single().daysLeft)
        assertEquals(phone.resolve("a.txt"), bin.all().single().home)
    }

    @Test
    fun `deleted for good is only what was chosen`() {
        put(file("Trip/a.txt"), file("b.txt"))
        val a = bin.all().filter { it.home.name == "a.txt" }
        assertEquals(1, bin.remove(a, Going).files)
        assertEquals(listOf("b.txt"), bin.all().map { it.home.name })
    }

    @Test
    fun `what cannot go into the bin stays where it is`() {
        val outside = folder.newFile("outside.txt")
        assertEquals(listOf("outside.txt", "no.txt", "0"), put(outside, phone.resolve("no.txt"), phone).left)
        assertTrue(outside.exists())
        file("a.txt")
        phone.resolve(".CleanFolder").deleteRecursively()
        file(".CleanFolder") // something else has the name of the bin
        assertEquals(listOf("a.txt"), put(phone.resolve("a.txt")).left)
        assertTrue(phone.resolve("a.txt").exists())
    }

    @Test
    fun `strange things in the hidden folder change nothing`() {
        put(file("a.txt"))
        val inBin = phone.resolve(".CleanFolder")
        inBin.resolve("1-1-3").mkdir()
        inBin.resolve("Holiday").mkdir()
        inBin.resolve("99999999999999999999999-1-1").mkdir()
        assertEquals(listOf("a.txt"), bin.all().map { it.home.name })
        bin.clean()
        assertFalse(inBin.resolve("1-1-3").exists())
        assertTrue(inBin.resolve("Holiday").exists())
    }
}
