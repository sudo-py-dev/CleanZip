package com.cleanzip.app.files

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class FoldersTest {
    @get:Rule val folder = TemporaryFolder()
    private val phone by lazy { folder.newFolder("0") }
    private val card by lazy { folder.newFolder("1A2B") }
    private val folders by lazy { Folders { listOf(phone, card) } }

    @Test
    fun `folders first, then files, without hidden ones`() {
        phone.resolve("Work").mkdir()
        phone.resolve("Work/a").mkdir()
        listOf("b.zip", "a10.jpg", "a9.jpg", ".hidden").forEach { phone.resolve(it).writeText("1234") }
        val items = folders.counted(checkNotNull(folders.list(phone)))
        assertEquals(listOf("Work", "a9.jpg", "a10.jpg", "b.zip"), items.map { it.file.name })
        assertEquals(listOf(Kind.FOLDER, Kind.PICTURE, Kind.PICTURE, Kind.ARCHIVE), items.map { it.kind })
        assertEquals(listOf(1L, 4L, 4L, 4L), items.map { it.amount })
    }

    @Test
    fun `the way up ends in front of the storages`() {
        val deep = phone.resolve("a/b").apply { mkdirs() }
        assertEquals(phone.resolve("a"), folders.parentOf(deep))
        assertNull(folders.parentOf(phone))
        assertEquals(listOf(Kind.PHONE, Kind.CARD), folders.list(null)?.map { it.kind })
        assertEquals(phone, folders.storageOf(deep))
    }

    @Test
    fun `a folder that is gone is not an empty one`() = assertNull(folders.list(phone.resolve("gone")))

    @Test
    fun `it starts with Download`() {
        assertEquals(phone, folders.start())
        phone.resolve("Download").mkdir()
        assertEquals("Download", folders.start()?.name)
    }
}
