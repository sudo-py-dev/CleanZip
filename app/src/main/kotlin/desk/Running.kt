package com.cleanfolder.app.desk

import com.cleanfolder.app.engine.Answer
import com.cleanfolder.app.engine.Choice
import com.cleanfolder.app.engine.Watcher
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.runBlocking
import java.io.File

/** Stands between the engine and the screen while one job runs. */
internal class Running(
    private val size: Long,
    private val clock: () -> Long,
    private val onAsk: (Question.SameName?) -> Unit,
    private val onWork: (Work) -> Unit,
) : Watcher {
    @Volatile
    override var isStopped = false // why: Stop comes from the screen
        private set

    @Volatile
    private var waiting: CompletableDeferred<Answer>? = null // why: Stop has to end the waiting too

    // why: the time of the work, less the time that it waited for a person
    @Volatile
    private var start = clock()

    @Volatile
    private var told = 0L

    fun stop() {
        isStopped = true
        waiting?.complete(NO_ANSWER)
    }

    override fun onProgress(
        part: Float,
        reached: Int,
    ) {
        val time = clock()
        if (time - told < STEP_MS) return
        told = time
        onWork(Work(size, part, reached, secondsLeft(time - start, part)))
    }

    override fun sameName(file: File): Answer {
        val answer = CompletableDeferred<Answer>().also { waiting = it }
        val asked = clock()
        if (isStopped) answer.complete(NO_ANSWER)
        onAsk(Question.SameName(file.name) { answer.complete(it) })
        return runBlocking { answer.await() }.also {
            onAsk(null)
            waiting = null
            start += clock() - asked
        }
    }

    private companion object {
        const val STEP_MS = 50L // small steps, and still time to draw them
        val NO_ANSWER = Answer(Choice.SKIP, isForAll = false)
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
