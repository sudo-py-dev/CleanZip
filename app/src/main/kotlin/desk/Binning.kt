package com.cleanfolder.app.desk

import com.cleanfolder.app.engine.Bin
import com.cleanfolder.app.engine.Binned
import com.cleanfolder.app.engine.Watcher
import com.cleanfolder.app.files.Kind
import com.cleanfolder.app.opening.Faced
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/** What the bin shows. */
data class InBin(
    /** Null while it is read for the first time. */
    val items: List<Binned>? = null,
    val chosen: Set<File> = emptySet(),
) {
    val ticked get() = items.orEmpty().filter { it.file in chosen }
}

/** What a person does in the bin: put back, or delete for good. */
class Binning internal constructor(
    private val now: MutableStateFlow<DeskState>,
    private val jobs: Jobs,
    private val bin: Bin,
    private val scope: CoroutineScope,
    private val io: CoroutineDispatcher,
    private val onEnd: (Job) -> Unit,
) {
    private val shown = MutableStateFlow(InBin())
    val state: StateFlow<InBin> = shown.asStateFlow()

    /** Opened anew: nothing is chosen. */
    fun open() {
        now.update { it.rested() }
        shown.update { it.copy(chosen = emptySet()) }
        read()
    }

    fun chooseNone() = shown.update { it.copy(chosen = emptySet()) }

    fun read() {
        scope.launch {
            val items = withContext(io) { bin.all() }
            shown.update { old ->
                old.copy(items = items, chosen = items.mapTo(HashSet()) { it.file }.apply { retainAll(old.chosen) })
            }
        }
    }

    fun turn(binned: Binned) {
        now.update { it.rested() }
        shown.update {
            it.copy(
                chosen =
                    if (binned.file in
                        it.chosen
                    ) {
                        it.chosen - binned.file
                    } else {
                        it.chosen + binned.file
                    },
            )
        }
    }

    /** All of them, or none when all are chosen already. */
    fun turnAll() {
        now.update { it.rested() }
        shown.update { old ->
            val all =
                old.items
                    .orEmpty()
                    .map { it.file }
                    .toSet()
            old.copy(chosen = if (old.chosen == all) emptySet() else all)
        }
    }

    fun putBack() {
        val files = shown.value.ticked.ifEmpty { return }
        run(files, JobKind.MOVE) { watcher ->
            val back = bin.back(files, watcher)
            Ending.Done(back.made, back.made.size, 0, Notice.PutBack(back.made.size, back.left.size))
        }
    }

    /** It asks first, because there is no way back. */
    fun delete() {
        ask(shown.value.ticked)
    }

    /** All that waits in the bin of this [storage]. */
    fun empty(
        storage: File,
        then: () -> Unit,
    ) {
        scope.launch {
            ask(withContext(io) { bin.all() }.filter { it.file.startsWith(storage) }, then)
        }
    }

    private fun ask(
        files: List<Binned>,
        then: () -> Unit = {},
    ) {
        if (files.isEmpty()) return then()
        now.ask(
            Question.Delete(files.map { it.faced() }, files.sumOf { it.size }, isForGood = true) {
                now.ask(null)
                run(files, JobKind.DELETE, then) { bin.remove(files, it).toEnding(isInBin = false) }
            },
        )
    }

    private fun run(
        files: List<Binned>,
        kind: JobKind,
        then: () -> Unit = {},
        work: (Watcher) -> Ending,
    ) = jobs.add(Job(0, kind, files.first().home, Work(0)), work, { job ->
        onEnd(job)
        read()
        then()
    })
}

private fun Binned.faced() = Faced(home.name, if (isFolder) Kind.FOLDER else Kind.of(home.name), file)
