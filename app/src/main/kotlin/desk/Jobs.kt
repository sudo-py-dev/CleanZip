package com.cleanfolder.app.desk

import com.cleanfolder.app.engine.Problem
import com.cleanfolder.app.engine.Watcher
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong

/** The long work, away from the screen, one after the other in the order in which it came. */
class Jobs(
    private val scope: CoroutineScope,
    private val io: CoroutineDispatcher,
    private val clock: () -> Long,
) {
    private val now = MutableStateFlow(emptyList<Job>())
    val all: StateFlow<List<Job>> = now.asStateFlow()

    private val over = MutableSharedFlow<Job>(extraBufferCapacity = MOST)

    /** Each job when it is over. */
    val ended: SharedFlow<Job> = over.asSharedFlow()

    private val line = Mutex() // it lets them in as they came
    private val running = ConcurrentHashMap<Long, Running>()
    private val numbers = AtomicLong()

    /** [onAdded] gets its number. [run] works on another thread. It throws a [Problem], or gives how it ended. Then [onEnd] is told. */
    fun add(
        like: Job,
        run: (Watcher) -> Ending,
        onEnd: (Job) -> Unit,
        onAdded: (Long) -> Unit = {},
    ) {
        val id = numbers.incrementAndGet()
        val isWaiting = now.value.any { it.isOpen }
        now.update { it.withoutOld() + like.copy(id = id, work = like.work.copy(isWaiting = isWaiting)) }
        onAdded(id)
        scope.launch {
            line.withLock {
                val job = now.value.find { it.id == id } ?: return@launch // taken out while it waited
                val watcher =
                    Running(job.work.size, clock, { asks -> change(id) { it.copy(asks = asks) } }) { work ->
                        change(id) { it.copy(work = work) }
                    }
                running[id] = watcher
                change(id) { it.copy(work = it.work.copy(isWaiting = false)) }
                val ending = endOf(watcher, run)
                running -= id
                change(id) { it.copy(ending = ending, asks = null) }
                val done = now.value.find { it.id == id } ?: return@launch
                over.tryEmit(done)
                onEnd(done)
            }
        }
    }

    private suspend fun endOf(
        watcher: Running,
        run: (Watcher) -> Ending,
    ): Ending =
        try {
            withContext(io) { run(watcher) }
        } catch (problem: Problem) {
            Ending.Failed(problem)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            Ending.Failed(Problem.Unreadable()) // whatever a strange file does, the next job goes on
        }

    /** One that waits is gone at once. One at work ends as soon as it can. */
    fun stop(id: Long) {
        running[id]?.stop() ?: now.update { all -> all.filterNot { it.id == id && it.isOpen } }
        change(id) { it.copy(asks = null) }
    }

    /** Stop, pressed in the question of a job. */
    fun stopAsking() = now.value.find { it.asks != null }?.let { stop(it.id) }

    fun forgetEnded() = now.update { all -> all.filter { it.isOpen } }

    fun forget(id: Long) = now.update { all -> all.filterNot { it.id == id && !it.isOpen } }

    private fun change(
        id: Long,
        how: (Job) -> Job,
    ) = now.update { all -> all.map { if (it.id == id) how(it) else it } }

    private fun List<Job>.withoutOld() = filter { it.isOpen || indexOf(it) > size - MOST }

    private companion object {
        const val MOST = 50 // older ones are of no interest
    }
}
