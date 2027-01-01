package com.cleanfolder.app.desk

import com.cleanfolder.app.engine.Answer
import com.cleanfolder.app.engine.Choice
import com.cleanfolder.app.engine.Problem
import com.cleanfolder.app.engine.Watcher
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.util.concurrent.CopyOnWriteArrayList

class JobsTest {
    private val jobs = Jobs(CoroutineScope(Dispatchers.Unconfined), Dispatchers.IO) { System.nanoTime() / 1_000_000 }
    private val done = Ending.Done(emptyList(), 1, 1)

    private fun until(test: (List<Job>) -> Boolean) = runBlocking { withTimeout(10_000) { jobs.all.first(test) } }

    private fun add(
        name: String,
        run: (Watcher) -> Ending,
    ) = jobs.add(Job(0, JobKind.COMPRESS, File(name), Work(100)), run, {})

    @Test
    fun `five jobs run one after the other, in order`() {
        val ran = CopyOnWriteArrayList<String>()
        val gate = CompletableDeferred<Unit>()
        (1..5).forEach { number ->
            add("$number") {
                ran += "begin $number"
                runBlocking { gate.await() }
                ran += "end $number"
                done
            }
        }
        assertEquals(listOf(false, true, true, true, true), jobs.all.value.map { it.work.isWaiting })
        gate.complete(Unit)
        until { all -> all.none { it.isOpen } }
        assertEquals((1..5).flatMap { listOf("begin $it", "end $it") }, ran.toList())
    }

    @Test
    fun `a waiting job can be taken out, and one at work is stopped`() {
        add("a") { watcher ->
            while (!watcher.isStopped) Thread.sleep(5)
            Ending.Stopped(2, emptyList())
        }
        add("b") { error("it was taken out") }
        add("c") { done }
        jobs.stop(2)
        assertEquals(listOf(1L, 3L), jobs.all.value.map { it.id })
        jobs.stop(1)
        val all = until { all -> all.none { it.isOpen } }
        assertTrue(all.first().ending is Ending.Stopped && all.last().ending is Ending.Done)
        jobs.forgetEnded()
        assertTrue(jobs.all.value.isEmpty())
    }

    @Test
    fun `one that fails in any way does not hold the others`() {
        add("a") { throw Problem.CannotWrite() }
        add("b") { error("something nobody thought of") }
        add("c") { done }
        val all = until { all -> all.size == 3 && all.none { it.isOpen } }
        assertTrue((all[0].ending as Ending.Failed).problem is Problem.CannotWrite)
        assertTrue(all[1].ending is Ending.Failed && all[2].ending is Ending.Done)
    }

    @Test
    fun `an answer goes to its own job, and Stop ends the waiting`() {
        val heard = CopyOnWriteArrayList<Choice>()
        repeat(2) {
            add("$it") { watcher ->
                heard += watcher.sameName(File("a.txt")).choice
                if (watcher.isStopped) Ending.Stopped(0, emptyList()) else done
            }
        }
        val asks = until { all -> all[0].asks != null }[0].asks
        assertNull(jobs.all.value[1].asks)
        asks?.answer?.invoke(Answer(Choice.REPLACE, false))
        until { all -> all[1].asks != null }
        assertNull(jobs.all.value[0].asks)
        asks?.answer?.invoke(Answer(Choice.KEEP_BOTH, false)) // a late second touch
        assertTrue(jobs.all.value[1].isOpen)
        jobs.stop(2)
        assertTrue(until { all -> all.none { it.isOpen } }[1].ending is Ending.Stopped)
        assertEquals(listOf(Choice.REPLACE, Choice.SKIP), heard.toList())
    }

    @Test
    fun `old ones are forgotten, but never one that is open`() {
        val gate = CompletableDeferred<Unit>()
        add("first") { done.also { runBlocking { gate.await() } } }
        repeat(60) { add("$it") { done } }
        assertEquals(61, jobs.all.value.size)
        gate.complete(Unit)
        until { all -> all.none { it.isOpen } }
        add("last") { done }
        assertFalse(jobs.all.value.size > 51)
        assertEquals(
            "last",
            jobs.all.value
                .last()
                .file.name,
        )
    }
}
