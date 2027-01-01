package com.cleanfolder.app.office

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class OldOfficeTest {
    @get:Rule val folder = TemporaryFolder()

    @Test
    fun `an old DOC gives its text, its headings and its tables`() {
        val story = OfficeSamples.open("trip.doc").office as Story
        assertTrue(story.isBare)
        val said = story.parts.map { it.say() }
        assertEquals("# Trip to the north", said[0])
        assertEquals("## What to take", said[2])
        assertTrue("Day | Place | Price\n1 | Rosh Pina | 400\nAll | 840" in said)
        assertTrue("More at the site" in said)
        assertTrue("שלום לכולם, ניפגש ב-10:00" in said)
        assertEquals("H2O is small", said.last())
    }

    @Test
    fun `what is in a file decides, and not its name`() {
        val file = folder.newFile("letter.doc")
        OfficeSamples.file("trip.rtf").copyTo(file, overwrite = true)
        assertEquals(
            "Trip to the north",
            (OfficeFiles.open(file).office as Story)
                .parts
                .first()
                .say()
                .trimStart('#', ' '),
        )
    }

    @Test
    fun `a file with a password says so`() {
        // Its name is the sign of a new file that is locked
        val sign = "WordDocument".toByteArray(Charsets.UTF_16LE)
        val bytes = OfficeSamples.file("trip.doc").readBytes()
        val at = bytes.indices.first { from -> sign.indices.all { bytes.getOrNull(from + it) == sign[it] } }
        val name = "EncryptedPackage".toByteArray(Charsets.UTF_16LE)
        name.copyInto(bytes, at)
        bytes[at + 64] = (name.size + 2).toByte()
        val file = folder.newFile("locked.docx").also { it.writeBytes(bytes) }
        assertThrows(OfficeLocked::class.java) { OfficeFiles.open(file) }
    }
}
