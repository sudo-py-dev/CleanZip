package com.cleanzip.app.desk

import com.cleanzip.app.files.AppUse
import com.cleanzip.app.files.Group
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** The main screen: what it counts, and the lists that it leads to. */
class HomingTest : OnDesk() {
    private fun file(
        path: String,
        size: Int = 1_000,
    ): File =
        phone.resolve(path).apply {
            parentFile?.mkdirs()
            writeBytes(ByteArray(size))
        }

    private fun look(test: (Home) -> Boolean) =
        runBlocking {
            withTimeout(10_000) {
                // One count at a time, so the last one is over first
                while (!test(desk.homing.state.value)) delay(20).also { desk.homing.look() }
                desk.homing.state.value
            }
        }

    private fun Home.names() = sight?.recent?.map { it.file.name }

    @Test
    fun `it counts the files, the apps and what can go`() {
        file("DCIM/a.jpg")
        installed.uses = listOf(AppUse("a", "A", 900, 300), AppUse("b", "B", 500, 100))
        val home = look { it.sight != null }
        assertEquals(listOf("a.jpg"), home.names())
        assertEquals(1_000L, home.sight?.sizes?.get(Group.PICTURES))
        assertEquals(2, home.apps)
        assertEquals(1_400L, home.appSize)
        assertEquals(400L, home.free)
    }

    @Test
    fun `it stays for the next start, without what is gone meanwhile`() {
        val gone = file("a.jpg")
        file("b.jpg")
        look { it.sight != null }
        assertEquals(
            2,
            keptHome.home
                ?.sight
                ?.recent
                ?.size,
        )
        gone.delete()
        assertEquals(listOf("b.jpg"), look { it.names() == listOf("b.jpg") }.names())
    }

    @Test
    fun `Clean phone begins with this count`() {
        file("DCIM/a.jpg")
        look { it.sight != null }
        desk.filling.open(isCleaning = true)
        assertTrue(checkNotNull(desk.filling.state.value).fill.isDone)
    }

    @Test
    fun `a kind shows its files from everywhere, and a folder takes its place again`() {
        file("DCIM/a.jpg")
        file("Download/b.zip")
        desk.go(Group.PICTURES)
        val state = until { it.group == Group.PICTURES && it.items != null }
        assertNull(state.folder)
        assertEquals(listOf("a.jpg"), state.items?.map { it.file.name })
        desk.go(download)
        assertNull(until { it.folder == download && it.items != null }.group)
    }

    @Test
    fun `files taken from a kind want a folder next`() {
        val photo = file("DCIM/a.jpg")
        desk.go(Group.PICTURES)
        until { it.group != null && it.items != null }
        desk.compressing.begin(photo)
        desk.take(isMove = false)
        val state = until { it.folder == phone }
        assertEquals(listOf(photo), state.tray?.files)
        assertNull(state.group)
    }

    @Test
    fun `after a file of a kind was deleted it is gone from the list`() {
        val photo = file("DCIM/a.jpg")
        file("DCIM/b.jpg")
        desk.go(Group.PICTURES)
        until { it.items?.size == 2 }
        desk.compressing.begin(photo)
        desk.picking.delete()
        (until { it.question != null }.question as Question.Delete).go()
        val state = until { it.items?.size == 1 }
        assertEquals(Group.PICTURES, state.group)
    }

    @Test
    fun `the apps are there by name when nobody may see their size`() {
        installed.names = listOf("B", "A")
        desk.homing.readApps()
        val apps =
            runBlocking {
                withTimeout(10_000) {
                    desk.homing.apps
                        .filterNotNull()
                        .first()
                }
            }
        assertEquals(listOf("B", "A"), apps.map { it.name })
        assertNull(apps.first().size)
    }
}
