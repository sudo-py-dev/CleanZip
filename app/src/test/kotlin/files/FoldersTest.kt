package com.cleanzip.app.files

import com.cleanzip.app.engine.zip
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
    fun `a folder with an archive from another app leads to the start`() {
        val home = folder.root.resolve("lent")
        val guest = home.resolve("1").apply { mkdirs() }
        val archive = guest.resolve("strange name").apply { writeText("x") }
        val phone = folder.root.resolve("phone").apply { resolve("Download").mkdirs() }
        val folders = Folders({ it?.parentFile == home }) { listOf(phone) }
        assertEquals(listOf(Item(archive, Kind.ARCHIVE, 1)), folders.list(guest))
        assertEquals(phone.resolve("Download"), folders.parentOf(guest))
        assertEquals(phone.resolve("Download"), folders.besides(archive))
        assertEquals(phone, folders.besides(phone.resolve("a.zip")))
    }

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
    fun `an archive under a strange name is one in the list`() {
        val zip = phone.zip("a.zip", "SKILL.md" to ByteArray(3))
        zip.copyTo(phone.resolve("b.skill"))
        zip.copyTo(phone.resolve("c.q1"))
        val first = checkNotNull(folders.list(phone))
        assertEquals(listOf(Kind.ARCHIVE, Kind.ARCHIVE, Kind.OTHER), first.map { it.kind })
        assertEquals(List(3) { Kind.ARCHIVE }, folders.counted(first).map { it.kind })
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

    @Test
    fun `the order that a person chose, with folders first`() {
        phone.resolve("Work").mkdir()
        listOf("b.zip" to 3, "a.jpg" to 1, ".c.jpg" to 2).forEach { (name, size) ->
            phone.resolve(name).apply { writeText("x".repeat(size)) }.setLastModified(9_000_000L - size * 1_000_000)
        }

        fun names(look: Look) = Folders(look = { look }) { listOf(phone) }.list(phone)?.map { it.file.name }
        assertEquals(listOf("Work", "a.jpg", "b.zip"), names(Look(SortBy.NAME)))
        assertEquals(listOf("Work", "b.zip", ".c.jpg", "a.jpg"), names(Look(SortBy.BIGGEST, hasHidden = true)))
        assertEquals(listOf("Work", "a.jpg", ".c.jpg", "b.zip"), names(Look(SortBy.NEWEST, hasHidden = true)))
        assertEquals("Work", names(Look(SortBy.KIND))?.first())
    }

    @Test
    fun `the first folder is the one that was chosen, as long as it is there`() {
        phone.resolve("Download").mkdir()
        val work = phone.resolve("Work").apply { mkdir() }
        val folders = Folders(first = { work }) { listOf(phone) }
        assertEquals(work, folders.home())
        work.delete()
        assertEquals("Download", folders.home()?.name)
    }
}
