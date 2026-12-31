package com.cleanzip.app.desk

import com.cleanzip.app.engine.Bin
import com.cleanzip.app.engine.Numbering
import com.cleanzip.app.engine.Problem
import com.cleanzip.app.engine.Removed
import com.cleanzip.app.engine.newFolder
import com.cleanzip.app.engine.newNames
import com.cleanzip.app.engine.rename
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import com.cleanzip.app.engine.renameAll as giveAll

/** Deletes what is chosen in the list, or gives it another name. */
class Picking internal constructor(
    private val now: MutableStateFlow<DeskState>,
    private val jobs: Jobs,
    private val bin: Bin,
    private val onEnd: (Job) -> Unit,
    private val onRenamed: () -> Unit,
    private val go: (File) -> Unit,
    private val scope: CoroutineScope,
    private val io: CoroutineDispatcher,
) {
    /** It asks first. Then they wait in the bin. */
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
            { bin.put(files, it).toEnding(isInBin = true) },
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

    /** All of them, or none. */
    fun renameAll(
        files: List<File>,
        bare: String,
        numbering: Numbering,
    ) {
        scope.launch {
            val new = withContext(io) { runCatching { newNames(files, bare, numbering).also(::giveAll).map { it.to } } }
            now.update { state ->
                val made = new.getOrNull().orEmpty()
                val problem = new.exceptionOrNull()
                when {
                    problem != null -> state.copy(notice = Notice.Failed(problem as? Problem ?: Problem.CannotWrite()))
                    // Who has walked on is not disturbed
                    state.folder == made.first().parentFile ->
                        state.rested().copy(picked = null, fresh = Fresh(made, made.first(), isFolder = false))
                    else -> state
                }
            }
            onRenamed()
        }
    }
}

internal fun Removed.toEnding(isInBin: Boolean) =
    if (isStopped) {
        Ending.Stopped(
            files,
            emptyList(),
        )
    } else {
        Ending.Done(emptyList(), files, 0, Notice.Deleted(files, left.size, isInBin))
    }
