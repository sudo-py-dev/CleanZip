package com.cleanfolder.app.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class NamesTest {
    @get:Rule val folder = TemporaryFolder()

    @Test
    fun `knows archives by their name`() {
        listOf(
            "a.rar",
            "A.ZIP",
            "a.tar.gz",
            "a.tgz",
            "a.tar.zst",
            "a.tzst",
            "a.7z.001",
            "a.part2.rar",
            "a.r00",
            "a.z01",
            "a.iso",
            "a.cb7",
            "a.deb",
            "a.crate",
        ).forEach { assertTrue(it, Names.isArchive(it)) }
        listOf("a.txt", "rar", "a.001", "a.r", "photo.jpg", "a.zipper").forEach { assertFalse(it, Names.isArchive(it)) }
    }

    @Test
    fun `the new folder has the name of the archive`() {
        mapOf(
            "Trip.rar" to "Trip",
            "Trip.part01.rar" to "Trip",
            "Trip.tar.gz" to "Trip",
            "Trip.tgz" to "Trip",
            "Trip.tar.zst" to "Trip",
            "Trip.7z.001" to "Trip",
            "Trip.tar.gz.001" to "Trip",
            "Notes.txt.gz" to "Notes.txt",
            "v1.2.zip" to "v1.2",
            "Notes.skill" to "Notes",
        ).forEach { (name, wanted) -> assertEquals(wanted, Names.folderFor(name)) }
    }

    @Test
    fun `any part leads to the first one`() {
        listOf("a.part1.rar", "a.part2.rar", "b.rar", "b.r00", "c.zip", "c.z01", "d.7z.001", "d.7z.002")
            .forEach { folder.newFile(it) }
        mapOf(
            "a.part2.rar" to "a.part1.rar",
            "b.r00" to "b.rar",
            "c.z01" to "c.zip",
            "d.7z.002" to "d.7z.001",
            "b.rar" to "b.rar",
        ).forEach { (tapped, first) -> assertEquals(first, Names.firstPart(folder.root.resolve(tapped)).name) }
    }

    @Test
    fun `a free name counts up`() {
        val first = folder.newFile("a.txt")
        folder.newFile("a (2).txt")
        assertEquals("a (3).txt", SafeName.free(first).name)
        assertEquals(".hidden (2)", SafeName.free(folder.newFile(".hidden")).name)
    }
}
