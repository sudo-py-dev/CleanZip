package com.cleanfolder.app.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.nio.charset.Charset

/** Archives from before Unicode. They do not say in which letters their names are. */
class OldLettersTest {
    @get:Rule val folder = TemporaryFolder()
    private val bench by lazy { Bench(folder.root) }
    private val dos = Charset.forName("IBM862")
    private val windows = Charset.forName("windows-1255")

    private fun zip(
        letters: Charset,
        vararg names: String,
    ): File = folder.root.zip("old.zip", *names.map { it to it.toByteArray() }.toTypedArray(), letters = letters)

    private fun names(file: File) =
        bench.archives
            .open(file)
            .entries
            .map { it.path }

    private val hebrew =
        arrayOf("שלום.txt", "תמונות/ים 2004.jpg", "תמונות/אמא ואבא.jpg", "סיכום word מסמך.doc", "readme.txt", "א.txt")

    @Test
    fun `old Hebrew names of DOS and of Windows are shown right`() {
        assertEquals(hebrew.asList(), names(zip(dos, *hebrew)))
        assertEquals(hebrew.asList() + "דו״ח.txt", names(zip(windows, *hebrew, "דו״ח.txt")))
    }

    @Test
    fun `old Hebrew names are extracted with the right names`() {
        val contents = bench.archives.open(zip(dos, *hebrew))
        val target = folder.newFolder("out")
        Extractor(bench.archives, bench.halves).extract(Order(contents, contents.entries, target, null), Run())
        hebrew.forEach { assertEquals(it, target.resolve(it).readText()) }
    }

    @Test
    fun `old names in other languages never become Hebrew`() {
        val others =
            mapOf(
                "IBM866" to listOf("Привет.txt", "ПРИВЕТ МИР.txt", "документ.doc"),
                "windows-1251" to listOf("привет.txt", "документ новый.doc", "книга.pdf"),
                "IBM850" to listOf("Müller.txt", "Bücher/für später.pdf", "été.txt", "à.txt"),
                "windows-1252" to listOf("élève.txt", "Bücher/für später.pdf"),
                "windows-1253" to listOf("καλημερα.txt", "φωτογραφιες.jpg"),
            )
        others.forEach { (letters, names) ->
            val shown = names(zip(Charset.forName(letters), *names.toTypedArray()))
            assertTrue("$letters $shown", shown.joinToString("").none { it in 'א'..'ת' })
        }
    }

    @Test
    fun `names in Unicode stay as they are`() {
        val names = listOf("שלום.txt", "Müller.txt", "Привет.txt", "日本.txt")
        assertEquals(names, names(zip(Charsets.UTF_8, *names.toTypedArray())))
    }

    @Test
    fun `an old Hebrew archive can be changed, and its names stay right`() {
        // Without the three words that go, nobody can tell the letters of the others
        val file = zip(dos, "שלום.txt", "אמא.txt", "אבא.txt", "aאb.txt", "cבd.txt")
        val new = folder.newFile("חדש.txt")
        val contents = bench.archives.open(file)
        assertEquals("שלום.txt", contents.entries.first().path)
        val change = Change(without = setOf(0, 1, 2), more = listOf(new))
        assertEquals(3, Changer(bench.archives, bench.halves, cores = 2).change(contents, null, change, Run())?.count)
        assertTrue(names(file).contains("חדש.txt"))
    }
}
