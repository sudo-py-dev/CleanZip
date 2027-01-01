package com.cleanfolder.app.desk

import com.cleanfolder.app.engine.Passed
import com.cleanfolder.app.engine.Remover
import com.cleanfolder.app.engine.Safe
import com.cleanfolder.app.engine.SafeKey
import com.cleanfolder.app.engine.Watcher
import com.cleanfolder.app.files.Kind
import com.cleanfolder.app.opening.Faced
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import java.io.File

/** The long work of the safe folder. It goes on when that is locked meanwhile, and its jobs name no file. */
class SafeWork internal constructor(
    private val now: MutableStateFlow<DeskState>,
    private val shown: MutableStateFlow<Guarded>,
    private val jobs: Jobs,
    private val safe: Safe,
    private val key: () -> SafeKey?,
    private val onEnd: (Job) -> Unit,
) {
    internal fun put(
        files: List<File>,
        key: SafeKey,
    ) = run(JobKind.HIDE, 0) { watcher -> safe.put(files, key, watcher).toEnding(Notice::Hidden) }

    /** What is chosen goes back to where it was. */
    fun takeOut() {
        val key = key() ?: return
        val chosen = ticked().ifEmpty { return }
        run(JobKind.UNHIDE, chosen.sumOf { it.size }) { watcher ->
            safe.takeOut(chosen, key, watcher).toEnding(Notice::PutBack)
        }
    }

    private fun Passed.toEnding(note: (Int, Int) -> Notice) =
        if (isStopped) {
            Ending.Stopped(files, emptyList())
        } else {
            Ending.Done(emptyList(), files, 0, note(files, left.size))
        }

    /** It asks first, because there is no way back. */
    fun delete() {
        val chosen = ticked().ifEmpty { return }
        now.ask(
            // Closed, so there is nothing to see of them
            Question.Delete(
                chosen.map { Faced(it.name, Kind.of(it.name), file = null) },
                chosen.sumOf { it.size },
                isForGood = true,
            ) {
                now.ask(null)
                run(JobKind.DELETE, 0) { Remover().remove(chosen.map { it.file }, it).toEnding(isInBin = false) }
            },
        )
    }

    private fun ticked() = shown.value.run { kept.orEmpty().filter { it.way in chosen } }

    private fun run(
        kind: JobKind,
        size: Long,
        work: (Watcher) -> Ending,
    ) {
        now.update { it.copy(notice = null) }
        shown.update { it.copy(chosen = emptySet()) }
        jobs.add(Job(0, kind, File(Safe.FOLDER), Work(size), isSecret = true), work, onEnd)
    }
}
