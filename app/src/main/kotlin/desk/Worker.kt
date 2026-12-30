package com.cleanzip.app.desk

import com.cleanzip.app.engine.Answer
import com.cleanzip.app.engine.Archives
import com.cleanzip.app.engine.Choice
import com.cleanzip.app.engine.Extractor
import com.cleanzip.app.engine.Halves
import com.cleanzip.app.engine.Order
import com.cleanzip.app.engine.Outcome
import com.cleanzip.app.engine.PictureCatcher
import com.cleanzip.app.engine.Problem
import com.cleanzip.app.engine.Watcher
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.isActive
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import java.io.File

/** The long work, away from the screen. One extraction at a time. */
class Worker(
    private val archives: Archives,
    private val halves: Halves,
    private val io: CoroutineDispatcher,
    private val clock: () -> Long,
) {
    @Volatile
    private var running: Running? = null // why: Stop comes from the screen, while the work is on another thread

    /** [ask] gets the name of a file that exists, and must call its answer once. Throws a [Problem]. */
    suspend fun extract(
        plan: Plan,
        ask: (String, (Answer) -> Unit) -> Unit,
        onWork: (Work) -> Unit,
    ): Outcome {
        val run = Running(plan, clock, ask, onWork)
        running = run
        return try {
            withContext(io) {
                val order = Order(plan.contents, plan.entries, plan.target, plan.password)
                Extractor(archives, halves).extract(order, run)
            }
        } finally {
            running = null
        }
    }

    fun stop() {
        running?.stop()
    }

    /** The first photos of an archive, small. Without a password a locked one shows none. */
    suspend fun pictures(
        inside: Inside,
        password: String?,
        onShot: (Shot) -> Unit,
    ) {
        val photos = PictureCatcher.choose(inside.contents, inside.root.files.toSet())
        if (photos.isEmpty() || (password == null && photos.any { it.isLocked })) return
        withContext(io) {
            val context = currentCoroutineContext()
            val catcher =
                PictureCatcher(password, { context.isActive }) { index, picture -> onShot(Shot(index, picture)) }
            try {
                archives.extract(inside.contents, password, photos, catcher)
            } catch (_: Problem) {
                // why: without pictures the archive is still open, and extracting it says what is wrong
            }
        }
    }
}

private class Running(
    private val plan: Plan,
    private val clock: () -> Long,
    private val ask: (String, (Answer) -> Unit) -> Unit,
    private val onWork: (Work) -> Unit,
) : Watcher {
    @Volatile
    override var isStopped = false // why: Stop comes from the screen
        private set

    @Volatile
    private var waiting: CompletableDeferred<Answer>? = null // why: Stop has to end the waiting too

    // why: the time of the work, less the time that it waited for a person
    private var start = clock()
    private var told = 0L

    fun stop() {
        isStopped = true
        waiting?.complete(Answer(Choice.SKIP, isForAll = false))
    }

    override fun onProgress(
        part: Float,
        reached: Int,
    ) {
        val time = clock()
        if (time - told < STEP_MS) return
        told = time
        onWork(Work(plan.size, part, reached, secondsLeft(time - start, part)))
    }

    override fun sameName(file: File): Answer {
        val answer = CompletableDeferred<Answer>().also { waiting = it }
        val asked = clock()
        if (!isStopped) ask(file.name) { answer.complete(it) } else stop()
        return runBlocking { answer.await() }.also {
            waiting = null
            start += clock() - asked
        }
    }

    private companion object {
        const val STEP_MS = 50L // small steps, and still time to draw them
    }
}

/** Null as long as it would only be a guess. */
internal fun secondsLeft(
    ms: Long,
    part: Float,
): Int? {
    if (ms < 1_000 || part < 0.02f) return null
    return (ms * (1 - part) / part / 1_000).toInt() + 1
}
