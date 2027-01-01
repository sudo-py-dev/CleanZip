package com.cleanfolder.app.desk

import com.cleanfolder.app.engine.Answer
import com.cleanfolder.app.engine.Choice
import com.cleanfolder.app.engine.Problem
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.util.concurrent.CountDownLatch

/** Files in the tray, through the folders, and down again. */
class CarryingTest : OnDesk() {
    private val work by lazy { phone.resolve("Work").apply { mkdir() } }

    private fun take(
        vararg files: File,
        isMove: Boolean = true,
    ) {
        desk.go(download)
        until { state -> files.all { file -> state.items.orEmpty().any { it.file == file } } }
        desk.compressing.begin()
        files.forEach(desk.compressing::turn)
        desk.carrying.take(isMove)
    }

    private fun file(name: String) = download.resolve(name).apply { writeText(name) }

    private fun put(into: File): DeskState {
        desk.go(into)
        desk.carrying.put()
        return until { it.trayJob?.isOpen == false || it.tray == null || it.question != null }
    }

    @Test
    fun `taken files come along, go down in another folder, and Undo brings them back`() {
        take(file("a.txt"), file("b.txt"))
        assertTrue(desk.state.value.isCarrying)
        assertNull(desk.state.value.picked)
        assertFalse(desk.state.value.canPut)
        assertEquals(10L, until { it.tray?.weight != null }.tray?.weight)
        val put = put(work)
        assertEquals(listOf("a.txt", "b.txt"), work.list()?.sorted())
        assertNull(put.notice)
        desk.carrying.undo()
        until { it.tray == null }
        assertEquals(listOf("a.txt", "b.txt"), download.list()?.sorted())
        assertTrue((until { it.notice != null }.notice as Notice.Carried).isBack)
    }

    @Test
    fun `a folder cannot be put into itself, and a copy may go beside its original`() {
        val trip = download.resolve("Trip").apply { mkdir() }
        take(trip)
        desk.go(trip)
        assertFalse(desk.state.value.canPut)
        desk.carrying.leave()
        assertNull(desk.state.value.tray)
        take(file("a.txt"), isMove = false)
        assertTrue(desk.state.value.canPut)
        put(download)
        assertEquals(listOf("Trip", "a (2).txt", "a.txt"), download.list()?.sorted())
    }

    @Test
    fun `the same name asks, and the next touch in a folder closes the tray`() {
        work.resolve("a.txt").writeText("old")
        take(file("a.txt"))
        val question = put(work).question as Question.SameName
        question.answer(Answer(Choice.KEEP_BOTH, false))
        until { it.trayJob?.isOpen == false }
        assertEquals(listOf("a (2).txt", "a.txt"), work.list()?.sorted())
        desk.go(phone)
        assertNull(desk.state.value.tray)
    }

    @Test
    fun `when it cannot be done the files stay in the tray, and the reason is said`() {
        take(file("a.txt"))
        desk.go(work)
        until { it.items != null }
        work.deleteRecursively()
        desk.carrying.put()
        val failed = until { it.notice != null && it.isCarrying }
        assertTrue((failed.notice as Notice.Failed).problem is Problem.CannotWrite)
        // The folder is gone, so the app goes to another one, and still says why
        assertTrue(until { it.folder != work && it.items != null }.notice is Notice.Failed)
        assertTrue(download.resolve("a.txt").exists())
    }

    @Test
    fun `a move that still waits for other work is stopped, and nothing went anywhere`() {
        val go = CountDownLatch(1)
        desk.jobs.add(
            Job(0, JobKind.TEST, download, Work(0)),
            { Ending.Stopped(0, emptyList()).also { go.await() } },
            {},
        )
        take(file("a.txt"))
        desk.go(work)
        desk.carrying.put()
        desk.jobs.stop(until { it.trayJob != null }.tray?.job ?: 0)
        until { it.tray == null }
        go.countDown()
        until { state -> state.jobs.none { it.isOpen } }
        assertTrue(download.resolve("a.txt").exists())
    }

    @Test
    fun `a new folder is opened when files are on their way, and shown when not`() {
        desk.go(download)
        desk.picking.newFolder("One")
        val one = download.resolve("One")
        assertEquals(
            listOf(one),
            desk.state.value.fresh
                ?.made,
        )
        desk.picking.newFolder("One")
        assertTrue((desk.state.value.notice as Notice.Failed).problem is Problem.NameTaken)
        take(file("a.txt"))
        desk.picking.newFolder("Two")
        assertEquals(download.resolve("Two"), desk.state.value.folder)
        assertTrue(desk.state.value.canPut)
    }

    @Test
    fun `files on their way are still there when the app comes back, and not once they are down`() {
        val kept =
            object : KeptTray {
                override var tray: Tray? = Tray(listOf(file("a.txt")), isMove = true) // why: it is the store
            }
        val now = MutableStateFlow(DeskState(folder = work))
        val scope = CoroutineScope(Dispatchers.Unconfined)
        val jobs = Jobs(scope, Dispatchers.Unconfined) { 0 }
        val carrying = Carrying(now, jobs, mover, kept, scope, Dispatchers.Unconfined) {}
        assertTrue(now.value.canPut)
        carrying.put()
        assertNull(kept.tray)
        assertEquals(listOf("a.txt"), work.list()?.asList())
    }
}
