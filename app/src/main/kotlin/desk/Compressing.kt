package com.cleanfolder.app.desk

import com.cleanfolder.app.engine.Compressor
import com.cleanfolder.app.engine.Recipe
import com.cleanfolder.app.files.Item
import com.cleanfolder.app.files.Kind
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import java.io.File

/** Choosing files in a folder, and making a job out of them. */
class Compressing internal constructor(
    private val now: MutableStateFlow<DeskState>,
    private val jobs: Jobs,
    private val compressor: Compressor,
    private val onEnd: (Job) -> Unit,
) {
    /** With [first], when a long press on it began the choosing. */
    fun begin(first: File? = null) =
        now.update { it.rested().copy(picked = setOfNotNull(first), opened = null, adding = null, isHiding = false) }

    fun leave() = now.update { it.copy(picked = null, adding = null, isHiding = false) }

    fun turn(file: File) =
        now.update { state ->
            val picked = state.picked ?: return@update state
            val next = if (file in picked) picked - file else picked + file
            // Without a tick nobody is choosing any more, unless files are looked for
            state.copy(picked = next.takeIf { it.isNotEmpty() || state.isGathering })
        }

    /** Everything here, or nothing when all is chosen already. */
    fun turnAll() =
        now.update { state ->
            val all =
                state.items
                    .orEmpty()
                    .filter { it.kind != Kind.PHONE && it.kind != Kind.CARD }
                    .map(Item::file)
                    .toSet()
            val next = if (state.picked == all) emptySet() else all
            state.copy(picked = next.takeIf { it.isNotEmpty() || state.isGathering }, opened = null, notice = null)
        }

    fun start(recipe: Recipe) {
        val size =
            now.value.items
                .orEmpty()
                .filter { it.file in recipe.sources && !it.isFolder }
                .sumOf { it.amount ?: 0 }
        leave()
        jobs.add(
            Job(0, JobKind.COMPRESS, recipe.target, Work(size), recipe.sources.first()),
            { watcher ->
                val made = compressor.compress(recipe, watcher)
                if (made == null) Ending.Stopped(0, emptyList()) else Ending.Done(made.files, made.count, made.weight)
            },
            onEnd,
        )
        now.update { it.with(jobs.all.value) }
    }
}
