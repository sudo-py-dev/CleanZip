package com.cleanfolder.app.desk

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit

/** The safe folder as a person uses it. */
class GuardingTest : OnDesk() {
    private val guarding get() = desk.guarding

    private fun safe(test: (Guarded) -> Boolean) = runBlocking { withTimeout(20_000) { guarding.state.first(test) } }

    private fun file(name: String) =
        download.resolve(name).apply {
            parentFile?.mkdirs()
            writeText("private $name")
        }

    private fun make(): String {
        guarding.look()
        safe { it.isMade == false }
        guarding.make("summer day")
        val code = safe { it.isOpen && !it.isBusy }.code
        guarding.codeWritten()
        safe { it.code == null }
        return checkNotNull(code)
    }

    private fun put(vararg names: String) {
        val before = guarding.state.value.count
        guarding.put(names.map(::file))
        safe { it.count == before + names.size }
    }

    private fun unlock(password: String = "summer day") {
        guarding.unlock(password)
        safe { !it.isBusy && (it.isOpen || it.isWrong) }
    }

    private fun line(name: String) = safe { true }.lines.single { it.name == name }

    private fun view(name: String): File {
        val seen = LinkedBlockingQueue<File>()
        guarding.walking.view(line(name)) { seen.add(it) }
        return checkNotNull(seen.poll(20, TimeUnit.SECONDS))
    }

    @Test
    fun `a file goes in, is gone from its folder, and comes back to it`() {
        make()
        put("a.txt")
        assertFalse(download.resolve("a.txt").exists())
        assertEquals(1, (until { it.notice is Notice.Hidden }.notice as Notice.Hidden).files)
        guarding.walking.turn(line("a.txt"))
        guarding.working.takeOut()
        until { it.notice is Notice.PutBack }
        assertEquals("private a.txt", download.resolve("a.txt").readText())
        assertEquals(0, safe { it.count == 0 }.lines.size)
    }

    @Test
    fun `no job names a private file`() {
        make()
        put("passport.pdf")
        val job =
            desk.jobs.all.value
                .single()
        assertTrue(job.isSecret)
        assertFalse(job.toString().contains("passport"))
    }

    @Test
    fun `it is locked when the person leaves, and only the password opens it`() {
        make()
        put("a.txt")
        guarding.leave()
        assertNull(guarding.state.value.kept)
        unlock("winter day")
        assertTrue(guarding.state.value.isWrong)
        assertNull(guarding.state.value.kept)
        unlock()
        assertEquals(1, guarding.state.value.count)
    }

    @Test
    fun `the code opens it with a new password, and the old one does not any more`() {
        val code = make()
        put("a.txt")
        guarding.leave()
        guarding.rescue("WRONG-CODE", "autumn day")
        assertTrue(safe { !it.isBusy && it.isWrong }.kept == null)
        guarding.rescue(code, "autumn day")
        assertEquals(1, safe { it.isOpen && !it.isBusy }.count)
        guarding.leave()
        unlock()
        assertTrue(guarding.state.value.isWrong)
        unlock("autumn day")
        assertTrue(guarding.state.value.isOpen)
    }

    @Test
    fun `a code that nobody wrote down comes again as another one`() {
        guarding.look()
        guarding.make("summer day")
        val first = safe { it.isOpen && !it.isBusy }.code
        guarding.leave()
        unlock()
        val second = guarding.state.value.code
        assertNotNull(second)
        assertNotEquals(first, second)
    }

    @Test
    fun `the old code counts until the new one is written down`() {
        val code = make()
        guarding.newCode()
        guarding.keepOldCode()
        assertNotNull(safe { true }.kept)
        assertNotNull(safe { !it.isBusy }.let { safe.lock.openWithCode(code) })
    }

    @Test
    fun `files that were chosen while it is locked wait for the password`() {
        make()
        guarding.leave()
        guarding.put(listOf(file("a.txt")))
        assertTrue(download.resolve("a.txt").exists())
        // The app goes away for a moment, such as for the finger
        guarding.lock()
        unlock()
        safe { it.count == 1 }
        assertFalse(download.resolve("a.txt").exists())
    }

    @Test
    fun `after the person gives up, nothing waits for it`() {
        make()
        guarding.leave()
        guarding.put(listOf(file("a.txt")))
        guarding.leave()
        unlock()
        assertEquals(0, guarding.state.value.count)
        assertTrue(download.resolve("a.txt").exists())
    }

    @Test
    fun `a file is looked at from a private copy, which is gone when it locks`() {
        make()
        put("a.txt")
        val seen = view("a.txt")
        assertEquals("private a.txt", seen.readText())
        assertTrue(guarding.owns(seen))
        desk.writing.open(seen, isFixed = true)
        runBlocking { withTimeout(20_000) { desk.writing.state.first { it != null } } }
        assertFalse(
            desk.writing.state.value!!
                .paper.canWrite,
        )
        guarding.lock()
        assertNull(desk.writing.state.value)
        runBlocking { withTimeout(20_000) { while (seen.exists()) kotlinx.coroutines.delay(10) } }
    }

    @Test
    fun `folders keep their place, with files first`() {
        make()
        file("Contracts/Old/one.txt")
        guarding.put(listOf(download.resolve("Contracts"), file("z.txt")))
        safe { it.count == 2 }
        assertEquals(listOf("z.txt", "Contracts"), safe { true }.lines.map { it.name })
        guarding.walking.enter("Contracts")
        guarding.walking.enter(line("Old").way)
        assertEquals(listOf("one.txt"), safe { true }.lines.map { it.name })
        assertTrue(guarding.walking.back())
        assertEquals("Contracts", safe { true }.way)
        assertTrue(guarding.walking.back())
        assertFalse(guarding.walking.back())
    }

    @Test
    fun `it is deleted for good after a question`() {
        make()
        put("a.txt", "b.txt")
        guarding.walking.turnAll()
        guarding.working.delete()
        val question = desk.state.value.question as Question.Delete
        assertTrue(question.isForGood)
        question.go()
        safe { it.isOpen && it.count == 0 }
        assertEquals(emptyList<String>(), download.list()?.asList())
    }

    @Test
    fun `the finger opens it, until another safe folder is there`() {
        make()
        guarding.keepFinger(finger.toClose())
        assertTrue(safe { true }.hasFinger)
        guarding.leave()
        guarding.unlock(checkNotNull(guarding.forFinger(isNew = false)))
        safe { it.isOpen }
        guarding.leave()
        // As after the app was removed, and the folder made anew
        phone
            .listFiles()
            .orEmpty()
            .filter { it.name.startsWith(".") }
            .forEach { it.deleteRecursively() }
        safe.lock.make("another one")
        guarding.unlock(finger.toClose())
        assertFalse(safe { !it.isBusy && it.isWrong }.isOpen)
        assertFalse(finger.isOn)
    }

    @Test
    fun `nothing of it is in a list or a search of the phone`() {
        make()
        put("a.txt")
        desk.go(phone)
        val items = until { it.items != null && it.folder == phone }.items.orEmpty()
        assertEquals(listOf("Download"), items.map { it.file.name })
    }

    @Test
    fun `files are chosen for it in any folder, and it stays open behind them`() {
        make()
        guarding.choose()
        desk.go(download)
        file("a.txt")
        desk.go(download)
        until { state -> state.items.orEmpty().any { it.file.name == "a.txt" } }
        assertTrue(desk.state.value.isHiding)
        tap(download.resolve("a.txt"))
        guarding.put(
            desk.state.value.picked
                .orEmpty()
                .toList(),
        )
        assertFalse(desk.state.value.isHiding)
        assertEquals(1, safe { it.count == 1 }.count)
    }
}
