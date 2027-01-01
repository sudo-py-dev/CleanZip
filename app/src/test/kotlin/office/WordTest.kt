package com.cleanfolder.app.office

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File
import java.io.IOException
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

@RunWith(RobolectricTestRunner::class)
class WordTest {
    @get:Rule val folder = TemporaryFolder()

    private fun story(name: String) = OfficeSamples.open(name).office as Story

    private fun Story.line(words: String) = parts.filterIsInstance<Part.Line>().first { it.text.startsWith(words) }

    /** A DOCX with only this inside. */
    private fun docx(
        body: String,
        others: Map<String, String> = emptyMap(),
    ): File {
        val file = folder.newFile()
        ZipOutputStream(file.outputStream()).use { zip ->
            val all =
                others +
                    (
                        "word/document.xml" to
                            "<w:document xmlns:w=\"w\" xmlns:r=\"a/relationships\"><w:body>$body</w:body></w:document>"
                    )
            all.forEach { (name, text) ->
                zip.putNextEntry(ZipEntry(name))
                zip.write(text.toByteArray())
            }
        }
        return file
    }

    @Test
    fun `a DOCX, an ODT and an RTF give the same page`() {
        val wanted =
            listOf(
                "Trip to the north",
                "We leave on Friday and come back on Sunday. All of it costs 1,240.",
                "What to take",
                "• Water",
                "• Hats",
                "• Against the sun",
                "1. Pack",
                "2. Drive",
                "Day | Place | Price\n1 | Rosh Pina | 400\nAll<2> | 840",
                "In the middle",
                "[picture]",
                "More at the site",
                "שלום לכולם, ניפגש ב-10:00",
                "H2O is small",
            )
        listOf("trip.docx", "trip.odt", "trip.rtf").forEach { name ->
            val said = story(name).parts.map { if (it is Part.Shot) "[picture]" else it.say().trimStart('#', ' ') }
            assertEquals(name, wanted, said.filter { it.isNotEmpty() })
        }
    }

    @Test
    fun `words keep how they look`() {
        listOf("trip.docx", "trip.odt", "trip.rtf").forEach { name ->
            val story = story(name)
            val looks = story.line("We leave").bits.associate { it.text to it.ink }
            assertTrue(name, looks.getValue("Friday").isBold)
            assertTrue(name, looks.getValue("Sunday").isItalic)
            val red = looks.getValue("1,240")
            assertEquals(name, 0xFFC00000.toInt(), red.color)
            assertTrue(name, red.isUnderlined)
            assertEquals(name, Side.CENTER, story.line("In the middle").side)
            assertEquals(
                name,
                "https://example.com/trip",
                story
                    .line("More")
                    .bits
                    .last()
                    .ink.link,
            )
            val small = story.line("H2O").bits
            assertEquals(name, -1, small[1].ink.raise)
            assertEquals(name, 8f / 11, small[2].ink.size, 0.01f)
            assertEquals(name, 1f, small[0].ink.size)
        }
    }

    @Test
    fun `Hebrew is read from the right`() =
        listOf("trip.docx", "trip.odt", "trip.rtf").forEach { name ->
            val line = story(name).line("שלום")
            assertEquals(name, true, line.isRtl)
            assertEquals(name, Side.START, line.side)
        }

    @Test
    fun `a picture can be taken out`() =
        listOf("trip.docx", "trip.odt", "trip.rtf").forEach { name ->
            OfficeSamples.open(name).use { file ->
                val shot = (file.office as Story).parts.filterIsInstance<Part.Shot>().single()
                assertNotNull(name, file.shots.bytes(shot.way))
            }
        }

    @Test
    fun `headings have a level`() {
        assertEquals(1, story("trip.docx").line("Trip").level)
        assertEquals(2, story("trip.odt").line("What").level)
    }

    @Test
    fun `text that was deleted with changes on is not there, and new text is`() {
        val file =
            docx(
                "<w:p><w:del><w:r><w:delText>old</w:delText></w:r></w:del><w:ins><w:r><w:t>new</w:t></w:r></w:ins></w:p>",
            )
        assertEquals(listOf("new"), (OfficeFiles.open(file).office as Story).parts.map { it.say() })
    }

    @Test
    fun `a text with no end is cut, and says so`() {
        val story =
            OfficeFiles
                .open(
                    docx("<w:p><w:r><w:t>a</w:t></w:r></w:p>".repeat(WordReader.MOST + 5)),
                ).office as Story
        assertTrue(story.isCut)
        assertEquals(WordReader.MOST, story.parts.size)
        assertFalse(story("trip.docx").isCut)
    }

    @Test
    fun `a strange file is no crash`() {
        val broken =
            listOf(
                docx("<w:p>"),
                docx("<w:tbl>".repeat(5_000)),
                folder.newFile().also { it.writeText("only words") },
                folder.newFile(),
                folder.newFile().also { it.writeBytes(byteArrayOf(80, 75, 3, 4, 9, 9)) },
            )
        broken.forEach { file -> assertThrows(IOException::class.java) { OfficeFiles.open(file) } }
    }

    @Test
    fun `half of a file is no crash`() {
        val names =
            listOf(
                "trip.docx",
                "trip.odt",
                "trip.rtf",
                "trip.doc",
                "budget.xlsx",
                "budget.ods",
                "budget.xls",
                "show.pptx",
                "show.odp",
                "show.ppt",
            )
        names.forEach { name ->
            val whole = OfficeSamples.file(name).readBytes()
            (1..8).forEach { part ->
                val file = folder.newFile().also { it.writeBytes(whole.copyOf(whole.size * part / 9)) }
                try {
                    val open = OfficeFiles.open(file)
                    (open.office as? Show)?.let { show -> repeat(show.count) { show.slide(it) } }
                } catch (_: IOException) {
                    // That is how it has to end
                }
            }
        }
    }

    @Test
    fun `bytes that were changed are no crash`() {
        val random = kotlin.random.Random(7)
        listOf("trip.rtf", "trip.doc", "budget.xls", "show.ppt").forEach { name ->
            val whole = OfficeSamples.file(name).readBytes()
            val file = folder.newFile()
            repeat(60) {
                val bytes = whole.copyOf()
                repeat(40) { bytes[random.nextInt(bytes.size)] = random.nextInt().toByte() }
                // The head says what kind it is
                whole.copyInto(bytes, 0, 0, 8)
                file.writeBytes(bytes)
                try {
                    OfficeFiles.open(file)
                } catch (_: IOException) {
                    // The same
                } catch (_: OfficeLocked) {
                    // One of the changed bytes says so
                }
            }
        }
    }

    @Test
    fun `the words of a formula stay`() {
        val run = { text: String -> "<m:r><m:t>$text</m:t></m:r>" }
        val formula = "<m:oMath><m:f><m:num>${run("a+b")}</m:num><m:den>${run("2")}</m:den></m:f></m:oMath>"
        val part =
            (
                OfficeFiles
                    .open(
                        docx("<w:p xmlns:m=\"m\"><w:r><w:t>x = </w:t></w:r>$formula</w:p>"),
                    ).office as Story
            ).parts.single()
        assertEquals("x = (a+b)/(2)", part.say())
    }
}
