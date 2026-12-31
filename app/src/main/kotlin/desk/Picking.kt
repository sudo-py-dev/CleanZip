package com.cleanzip.app.desk

import com.cleanzip.app.engine.Problem
import com.cleanzip.app.engine.Remover
import com.cleanzip.app.engine.newFolder
import com.cleanzip.app.engine.rename
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import java.io.File

/** Deletes what is chosen in the list, or gives it another name. */
class Picking internal constructor(
    private val now: MutableStateFlow<DeskState>,
    private val jobs: Jobs,
    private val onEnd: (Job) -> Unit,
    private val onRenamed: () -> Unit,
    private val go: (File) -> Unit,
) {
    /** It asks first, because there is no way back. */
    fun delete() {
        val state = now.value
        val chosen =
            state.items
                .orEmpty()
                .filter { it.file in state.picked.orEmpty() }
                .ifEmpty { return }
        now.ask(
            Question.Delete(chosen.first().file.name, chosen.size, chosen.any { it.isFolder }) {
                now.update { it.copy(asked = null, picked = null, notice = null) }
                run(chosen.map { it.file })
            },
        )
    }

    private fun run(files: List<File>) =
        jobs.add(
            Job(0, JobKind.DELETE, files.first(), Work(0)),
            { watcher ->
                val removed = Remover().remove(files, watcher)
                if (removed.isStopped) {
                    Ending.Stopped(removed.files, emptyList())
                } else {
                    val note = Notice.Deleted(removed.files, removed.left.size)
                    Ending.Done(emptyList(), removed.files, 0, note)
                }
            },
            onEnd,
        )

    /** Shown at once. With files on their way it is opened, because they want to go there. */
    fun newFolder(name: String) {
        val folder = now.value.folder ?: return
        try {
            val new = newFolder(folder, name)
            if (now.value.isCarrying) return go(new)
            now.update { it.rested().copy(fresh = Fresh(listOf(new), new, isFolder = false)) }
        } catch (problem: Problem) {
            now.update { it.copy(notice = Notice.Failed(problem)) }
        }
        onRenamed()
    }

    fun rename(
        file: File,
        name: String,
    ) {
        val problem =
            try {
                val new = rename(file, bare = name)
                now.update { it.copy(picked = null, fresh = Fresh(listOf(new), new)) }
                null
            } catch (problem: Problem) {
                problem
            }
        now.update { it.copy(notice = problem?.let(Notice::Failed)) }
        onRenamed()
    }
}
