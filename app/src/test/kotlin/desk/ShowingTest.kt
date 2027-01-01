package com.cleanfolder.app.desk

import com.cleanfolder.app.files.Item
import com.cleanfolder.app.files.Kind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Photos and videos in the big view. */
class ShowingTest : OnDesk() {
    private val names get() =
        desk.showing.state.value
            ?.items
            ?.map { it.file.name }

    private fun open(
        name: String,
        vararg others: String,
    ) {
        (others.toList() + name).forEach { download.resolve(it).writeText(it) }
        desk.go(download)
        val items = until { it.items?.size == others.size + 1 }.items.orEmpty()
        desk.showing.open(download.resolve(name), items, canChange = true)
    }

    private fun agree() = (until { it.question != null }.question as Question.Delete).go()

    @Test
    fun `only the photos and videos of the folder come one after the other`() {
        open("b.jpg", "a.mp4", "c.png", "notes.txt")
        assertEquals(listOf("a.mp4", "b.jpg", "c.png"), names)
        assertEquals(
            1,
            desk.showing.state.value
                ?.at,
        )
        desk.showing.turnTo(9)
        assertEquals(
            2,
            desk.showing.state.value
                ?.at,
        )
    }

    @Test
    fun `a deleted one goes into the bin, and the next one is shown`() {
        open("b.jpg", "a.jpg", "c.jpg")
        desk.showing.delete()
        assertEquals("Nothing goes before the answer", 3, names?.size)
        agree()
        assertEquals(
            "c.jpg",
            desk.showing.state.value
                ?.item
                ?.file
                ?.name,
        )
        until { it.notice is Notice.Deleted }
        assertFalse(download.resolve("b.jpg").exists())
        desk.showing.delete()
        agree()
        assertEquals(
            "After the last one the one before",
            "a.jpg",
            desk.showing.state.value
                ?.item
                ?.file
                ?.name,
        )
        desk.showing.delete()
        agree()
        assertNull(desk.showing.state.value)
    }

    @Test
    fun `a new name is shown at the same place, and a taken one gets a number`() {
        open("b.jpg", "a.jpg")
        desk.showing.rename("a")
        assertEquals(listOf("a.jpg", "a (2).jpg"), names)
        desk.showing.rename("Beach")
        assertEquals(listOf("a.jpg", "Beach.jpg"), names)
        assertTrue(download.resolve("Beach.jpg").exists())
    }

    @Test
    fun `move puts it into the tray and goes back to the folders`() {
        open("b.jpg", "a.jpg")
        desk.showing.take(isMove = true)
        assertNull(desk.showing.state.value)
        assertEquals(
            listOf(download.resolve("b.jpg")),
            desk.state.value.tray
                ?.files,
        )
    }

    @Test
    fun `what came out of an archive stands alone and cannot be changed`() {
        val file = folder.root.resolve("c.jpg").apply { writeText("c") }
        desk.showing.openAlone(file)
        assertEquals(
            listOf(Item(file, Kind.PICTURE, 1, file.lastModified())),
            desk.showing.state.value
                ?.items,
        )
        desk.showing.delete()
        desk.showing.rename("d")
        desk.showing.take(isMove = true)
        assertNull(desk.state.value.question)
        assertNull(desk.state.value.tray)
        assertTrue(file.exists())
    }
}
