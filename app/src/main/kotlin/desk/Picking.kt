package com.cleanfolder.app.desk

import com.cleanfolder.app.engine.Bin
import com.cleanfolder.app.engine.Numbering
import com.cleanfolder.app.engine.Problem
import com.cleanfolder.app.engine.Removed
import com.cleanfolder.app.engine.Remover
import com.cleanfolder.app.engine.newFolder
import com.cleanfolder.app.engine.newNames
import com.cleanfolder.app.engine.rename
import com.cleanfolder.app.files.Item
import com.cleanfolder.app.opening.faced
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import com.cleanfolder.app.engine.renameAll as giveAll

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
        delete(chosen)
    }

    internal fun delete(
        items: List<Item>,
        canBeForGood: Boolean = false,
        /** Asked for each once more, when the person has said yes. */
        isSure: (Item) -> Boolean = { true },
        onEnd: () -> Unit = {},
        onYes: () -> Unit = {},
    ) {
        val go = { isForGood: Boolean ->
            now.update { it.copy(asked = null, picked = null, notice = null) }
            onYes()
            val files = items.filter(isSure).map { it.file }
            if (files.isEmpty()) onEnd() else run(files, isForGood, onEnd)
        }
        val forGood = { go(true) }.takeIf { canBeForGood }
        val size = items.sumOf { it.amount ?: 0 }.takeIf { items.none(Item::isFolder) }
        now.ask(Question.Delete(items.map(Item::faced), size, goForGood = forGood) { go(false) })
    }

    private fun run(
        files: List<File>,
        isForGood: Boolean,
        then: () -> Unit,
    ) = jobs.add(
        Job(0, JobKind.DELETE, files.first(), Work(0)),
        {
            val removed = if (isForGood) Remover().remove(files, it) else bin.put(files, it)
            removed.toEnding(isInBin = !isForGood)
        },
        { job ->
            onEnd(job)
            then()
        },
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

    /** Its new place. Null when it keeps the old one. */
    fun rename(
        file: File,
        name: String,
    ): File? {
        val new =
            try {
                rename(file, bare = name)
            } catch (problem: Problem) {
                now.update { it.copy(notice = Notice.Failed(problem)) }
                null
            }
        if (new != null) now.update { it.copy(picked = null, notice = null, fresh = Fresh(listOf(new), new)) }
        onRenamed()
        return new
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
                    // There they are in many folders
                    state.group != null -> state.rested().copy(picked = null)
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
