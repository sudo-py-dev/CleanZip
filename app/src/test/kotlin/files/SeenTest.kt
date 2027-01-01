package com.cleanfolder.app.files

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

/** What the main screen knows after one way through all folders. */
class SeenTest {
    @get:Rule val folder = TemporaryFolder()
    private val phone get() = folder.root

    private fun file(
        path: String,
        size: Int = 10,
        time: Long = 1_000_000,
    ): File =
        phone.resolve(path).apply {
            parentFile?.mkdirs()
            writeBytes(ByteArray(size))
            setLastModified(time)
        }

    private fun sight() = checkNotNull(fillOf(phone, { false })).sight

    private fun List<Item>.names() = map { it.file.name }

    @Test
    fun `each kind has its size, and the folder Download too`() {
        file("DCIM/a.jpg", 30)
        file("Download/b.jpg", 5)
        file("Download/c.zip", 7)
        val sight = sight()
        assertEquals(35L, sight.sizes[Group.PICTURES])
        assertEquals(7L, sight.sizes[Group.ARCHIVES])
        assertEquals(0L, sight.sizes[Group.MUSIC])
        assertEquals(12L, sight.downloads)
    }

    @Test
    fun `the newest come first, and only as many as the screen shows`() {
        repeat(Sight.MOST + 5) { file("Download/$it.pdf", time = 1_000_000L + it * 10_000) }
        val recent = sight().recent
        assertEquals(Sight.MOST, recent.size)
        assertEquals(listOf("24.pdf", "23.pdf"), recent.names().take(2))
    }

    @Test
    fun `what apps keep for themselves is not shown`() {
        file("Android/data/app/a.jpg")
        file("Android/obb/app/b.zip")
        file(".thumbnails/c.jpg")
        file("Pictures/.hidden.jpg")
        file("Android/media/chat/d.jpg")
        file("Pictures/app.log")
        file("Pictures/empty.jpg", size = 0)
        assertEquals(listOf("d.jpg"), sight().recent.names())
        assertEquals(10L, sight().sizes[Group.PICTURES])
    }

    @Test
    fun `the phone and its card are one`() {
        val old = Item(File("/a/old.jpg"), Kind.PICTURE, 1, 1)
        val new = Item(File("/b/new.jpg"), Kind.PICTURE, 1, 2)
        val both =
            Sight(mapOf(Group.PICTURES to 1L), 3, listOf(old)) +
                Sight(mapOf(Group.PICTURES to 2L, Group.MUSIC to 4L), 5, listOf(new))
        assertEquals(Sight(mapOf(Group.PICTURES to 3L, Group.MUSIC to 4L), 8, listOf(new, old)), both)
    }
}

/** All files of one kind, wherever they are. */
class GatherTest {
    @get:Rule val folder = TemporaryFolder()
    private val phone by lazy { folder.newFolder("phone") }
    private val card by lazy { folder.newFolder("card") }
    private val folders by lazy { Folders { listOf(phone, card) } }

    private fun File.file(
        path: String,
        time: Long,
    ) = resolve(path).apply {
        parentFile?.mkdirs()
        writeText("x")
        setLastModified(time)
    }

    private fun gather(group: Group) = folders.gather(group)?.map { it.file.name }

    @Test
    fun `from the phone and the card, the newest first`() {
        phone.file("DCIM/a.jpg", 1_000_000)
        card.file("b.png", 9_000_000)
        phone.file("Deep/er/c.jpg", 5_000_000)
        phone.file("Deep/d.mp4", 6_000_000)
        phone.file("Android/data/app/e.jpg", 6_000_000)
        assertEquals(listOf("b.png", "c.jpg", "a.jpg"), gather(Group.PICTURES))
        assertEquals(listOf("d.mp4"), gather(Group.MOVIES))
        assertEquals(listOf("b.png", "d.mp4", "c.jpg", "a.jpg"), gather(Group.RECENT))
        assertEquals(emptyList<String>(), gather(Group.MUSIC))
    }

    @Test
    fun `it can be stopped`() {
        phone.file("a.jpg", 1_000_000)
        assertNull(folders.gather(Group.PICTURES) { true })
    }

    @Test
    fun `only photos and videos are known by how they look`() {
        assertTrue(Group.MOVIES.isSeen)
        assertFalse(Group.DOCUMENTS.isSeen)
    }
}
