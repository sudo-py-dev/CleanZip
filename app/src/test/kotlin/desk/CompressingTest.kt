package com.cleanfolder.app.desk

import com.cleanfolder.app.engine.Archives
import com.cleanfolder.app.engine.Borrowed
import com.cleanfolder.app.engine.Drafts
import com.cleanfolder.app.engine.Format
import com.cleanfolder.app.engine.Halves
import com.cleanfolder.app.engine.Recipe
import com.cleanfolder.app.engine.Viewed
import com.cleanfolder.app.files.Folders
import com.cleanfolder.app.files.Item
import com.cleanfolder.app.files.Kind
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import kotlin.random.Random

/** From choosing files to the new archive in the list. */
class CompressingTest {
    @get:Rule val folder = TemporaryFolder()
    private val phone by lazy { folder.newFolder("0") }
    private val halves by lazy { Halves(folder.root.resolve("halves")) }
    private val desk by lazy {
        phone
            .resolve("Work")
            .apply { mkdir() }
            .resolve("plan.txt")
            .writeText("plan")
        phone.resolve("a.txt").writeText("a")
        phone.resolve("b.txt").writeText("b")
        val scope = CoroutineScope(Dispatchers.Unconfined)
        val archives = Archives(folder.root.resolve("inner"))
        val jobs = Jobs(scope, Dispatchers.IO) { System.nanoTime() / 1_000_000 }
        Desk(
            Folders {
                listOf(phone)
            },
            archives,
            Borrowed(folder.root.resolve("borrowed")),
            Viewed(folder.root.resolve("viewed"), archives, halves),
            halves,
            Drafts(folder.root.resolve("drafts")),
            jobs,
            scope,
            Dispatchers.IO,
        ).apply { refresh() }
    }

    private fun until(test: (DeskState) -> Boolean): DeskState =
        runBlocking { withTimeout(20_000) { desk.state.first(test) } }

    private fun tap(name: String) = phone.resolve(name).let { desk.tap(Item(it, Kind.of(name), 1)) }

    @Test
    fun `chosen files become an archive, which stands above the first of them`() {
        until { it.items?.size == 3 && desk.state.value.items != null }
        desk.compressing.begin(phone.resolve("a.txt"))
        assertTrue(tap("b.txt"))
        assertEquals(
            setOf("a.txt", "b.txt"),
            desk.state.value.picked
                ?.map { it.name }
                ?.toSet(),
        )
        val sources =
            desk.state.value.picked
                .orEmpty()
                .toList()
        desk.compressing.start(Recipe(sources, phone.resolve("0.zip"), Format.ZIP))
        assertNull(desk.state.value.picked)
        val state = until { it.fresh != null }
        assertEquals("0.zip", state.fresh?.first?.name)
        assertEquals("a.txt", state.fresh?.beside?.name)
        assertFalse(state.fresh?.isFolder == true)
        until { all -> all.items?.any { it.file.name == "0.zip" } == true }
    }

    @Test
    fun `all, then none, and in another folder choosing begins anew`() {
        until { it.items?.size == 3 }
        desk.compressing.begin()
        desk.compressing.turnAll()
        assertEquals(
            3,
            desk.state.value.picked
                ?.size,
        )
        desk.compressing.turnAll()
        assertNull(desk.state.value.picked)
        desk.compressing.begin(phone.resolve("a.txt"))
        desk.tap(Item(phone.resolve("Work"), Kind.FOLDER, 1))
        assertNull(desk.state.value.picked)
        until {
            it.items
                ?.single()
                ?.file
                ?.name == "plan.txt"
        }
        assertEquals(
            "Work",
            desk.state.value.folder
                ?.name,
        )
    }

    @Test
    fun `a file that is gone ends it with a message`() {
        desk.compressing.start(Recipe(listOf(phone.resolve("gone")), phone.resolve("x.zip"), Format.ZIP))
        val notice = until { it.notice != null }.notice
        assertEquals("x.zip", (notice as Notice.Failed).name)
    }

    @Test
    fun `making and extracting wait for each other`() {
        phone.resolve("big").writeBytes(Random(1).nextBytes(20_000_000))
        until { it.items != null }
        desk.compressing.start(Recipe(listOf(phone.resolve("big")), phone.resolve("one.zip"), Format.ZIP))
        desk.compressing.start(Recipe(listOf(phone.resolve("a.txt")), phone.resolve("two.zip"), Format.ZIP))
        assertEquals(
            listOf(false, true),
            desk.state.value.jobs
                .map { it.work.isWaiting },
        )
        val ended = until { all -> all.jobs.none { it.isOpen } }.jobs
        assertTrue(ended.all { it.ending is Ending.Done })
    }

    @Test
    fun `the start says what was not finished, and it is gone`() {
        val half = halves.begin(phone, "Trip.zip").apply { writeText("half") }
        val list = folder.root.resolve("halves")
        val before = list.readBytes()
        halves.end(half)
        list.writeBytes(before)
        half.writeText("half")
        assertEquals("Trip.zip", (until { it.notice != null }.notice as Notice.Unfinished).name)
        assertFalse(half.exists())
    }

    @Test
    fun `what the start says is still there when the first folder opens after it`() {
        desk.go(null)
        desk.say(Notice.Unfinished("Trip.zip"))
        desk.refresh()
        assertTrue(until { it.folder != null && it.items != null }.notice is Notice.Unfinished)
    }
}
