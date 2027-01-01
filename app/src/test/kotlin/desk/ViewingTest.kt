package com.cleanfolder.app.desk

import com.cleanfolder.app.engine.PASSWORD
import com.cleanfolder.app.engine.sample
import com.cleanfolder.app.engine.zip
import com.cleanfolder.app.inside.Node
import com.cleanfolder.app.inside.Tree
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ViewingTest : OnDesk() {
    private fun file(name: String): Node {
        val inside =
            checkNotNull(
                desk.state.value.opened
                    ?.inside,
            )
        val at = inside.contents.files.first { it.path.endsWith(name) }
        return checkNotNull(Tree.fileWith(inside.root, at.index))
    }

    @Test
    fun `a file of the archive waits to be opened, and the archive stays open`() {
        open(download.zip("Trip.zip", "b/a.txt" to "hello".toByteArray(), "c.txt" to ByteArray(4)))
        desk.viewing.open(file("a.txt"), asks = true)
        val view = until { it.view != null }.view
        assertEquals("hello", view?.file?.readText())
        assertTrue(view?.asks == true)
        desk.viewing.seen()
        assertNull(desk.state.value.view)
        assertNull(desk.state.value.taking)
        assertEquals(listOf("Trip.zip"), download.list()?.asList())
    }

    @Test
    fun `a locked file asks for the password, and then opens`() {
        open(download.sample("rar5-locked.rar"))
        val first =
            checkNotNull(
                desk.state.value.opened
                    ?.inside,
            ).contents.files.first()
        desk.viewing.open(file(first.path))
        until { it.question is Question.Password }
        desk.answering.unlock(PASSWORD)
        until { it.view != null }
    }

    @Test
    fun `a small file that becomes huge asks before it opens`() {
        open(download.zip("big.zip", "a.txt" to ByteArray(12_000_000)))
        desk.viewing.open(file("a.txt"))
        assertTrue(until { it.question != null }.question is Question.Huge)
        desk.answering.allowHuge()
        assertEquals(12_000_000L, until { it.view != null }.view?.file?.length())
    }

    @Test
    fun `an archive in an archive opens too, and Back leads out to the first one`() {
        val inner = folder.root.zip("inner.zip", "deep.txt" to ByteArray(5))
        val outer = download.zip("Outer.zip", "inner.zip" to inner.readBytes())
        open(outer)
        desk.viewing.open(file("inner.zip"))
        until { it.opened?.item?.name == "inner.zip" && it.opened.inside != null }
        file("deep.txt")
        assertTrue(desk.back())
        assertEquals(outer, until { it.opened?.inside != null && it.opened.item == outer }.opened?.item)
        assertEquals(download, desk.state.value.folder)
    }
}
