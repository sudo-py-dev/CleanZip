package com.cleanfolder.app.engine

import com.cleanfolder.app.files.Kind
import com.cleanfolder.app.files.Stuffing
import net.sf.sevenzipjbinding.ArchiveFormat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class HeadsTest {
    @get:Rule val folder = TemporaryFolder()
    private val root get() = folder.root
    private val zip by lazy { root.zip("a.zip", "SKILL.md" to "# Hello".toByteArray()).readBytes() }

    private fun file(
        name: String,
        bytes: ByteArray,
    ) = root.resolve(name).apply { writeBytes(bytes) }

    @Test
    fun `the first bytes say if a skill is an archive, not its name`() {
        assertEquals(Kind.ARCHIVE, Kind.of(file("Notes.skill", zip)))
        assertEquals(Kind.OTHER, Kind.of(file("Text.skill", "name: Notes".toByteArray())))
        assertEquals(Kind.OTHER, Kind.of(file("Empty.skill", ByteArray(0))))
        assertEquals(Kind.OTHER, Kind.of(root.resolve("gone.skill")))
    }

    @Test
    fun `a name that nobody knows is looked into, but a document stays a document`() {
        assertEquals(Kind.ARCHIVE, Kind.within(file("strange.q1", zip)))
        assertEquals(Kind.ARCHIVE, Kind.within(file("strange", zip)))
        assertEquals(Kind.OTHER, Kind.within(file("strange.q2", byteArrayOf(1, 2, 3))))
        assertEquals(Kind.WORDS, Kind.within(file("Letter.docx", zip)))
        assertEquals(Kind.BOOK, Kind.within(file("Book.epub", zip)))
        assertEquals(Kind.APP, Kind.within(file("App.apk", zip)))
    }

    @Test
    fun `every kind that people send has its sign`() {
        listOf("rar4.rar", "rar5.rar").forEach { assertTrue(it, Heads.isArchive(root.sample(it))) }
        listOf(ArchiveFormat.TAR, ArchiveFormat.SEVEN_ZIP, ArchiveFormat.GZIP, ArchiveFormat.XZ, ArchiveFormat.BZIP2)
            .forEach { assertTrue("$it", Heads.isArchive(root.archive("a.$it", it, "a.txt" to ByteArray(3)))) }
        assertFalse(Heads.isArchive(file("a", "BZ is a word".toByteArray())))
    }

    @Test
    fun `a skill opens, takes a change, and its folder has its name`() {
        val skill = file("Notes.skill", zip)
        val contents = Archives(root.resolve("inner")).open(skill)
        assertEquals(listOf("SKILL.md"), contents.files.map { it.path })
        assertEquals(Format.ZIP, contents.format)
        assertEquals("Notes", Names.folderFor(skill.name))
        assertEquals(Stuffing.ARCHIVES, Stuffing.of(skill.name))
    }
}
