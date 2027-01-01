package com.cleanfolder.app.desk

import com.cleanfolder.app.engine.Facts
import com.cleanfolder.app.engine.Made
import com.cleanfolder.app.engine.Problem
import com.cleanfolder.app.engine.Recipe
import com.cleanfolder.app.engine.Watcher
import com.cleanfolder.app.engine.facts
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import java.io.File

/** The rare work with an archive that is open. */
class Tools internal constructor(
    private val now: MutableStateFlow<DeskState>,
    private val jobs: Jobs,
    private val opening: Opening,
    private val engines: Engines,
    private val onEnd: (Job) -> Unit,
) {
    fun test(): Unit =
        begin(::test) { archive, inside, password ->
            Job(0, JobKind.TEST, archive, Work(inside.contents.size)) to { watcher ->
                val tested = engines.tester.test(inside.contents, password, watcher)
                if (tested == null) {
                    Ending.Stopped(0, emptyList())
                } else {
                    val note = Notice.Tested(archive.name, tested.files, tested.broken.size)
                    Ending.Done(emptyList(), tested.files, inside.contents.size, note)
                }
            }
        }

    /** Makes a new archive as [recipe] says, with what is in the open one. */
    fun convert(recipe: Recipe): Unit =
        begin({ convert(recipe) }) { archive, inside, password ->
            Job(0, JobKind.CONVERT, recipe.target, Work(inside.contents.size), archive) to { watcher ->
                engines.converter.convert(inside.contents, password, recipe, watcher).ending()
            }
        }

    private fun begin(
        again: () -> Unit,
        make: (File, Inside, String?) -> Pair<Job, (Watcher) -> Ending>,
    ) {
        val opened = now.value.opened ?: return
        val inside = opened.inside ?: return
        opening.again = again
        val (job, run) = make(opened.item, inside, opening.password)
        now.update { it.copy(notice = null) }
        jobs.add(job, run, onEnd)
    }

    /** A new ZIP beside [broken] with all that is still whole in it. */
    fun mend(broken: File) {
        now.update { it.copy(notice = null) }
        val target = broken.resolveSibling("${broken.nameWithoutExtension}.fixed.zip")
        jobs.add(
            Job(0, JobKind.REPAIR, target, Work(broken.length()), broken),
            { watcher ->
                val mended = engines.mender.mend(broken, target, watcher)
                if (mended == null) {
                    Ending.Stopped(0, emptyList())
                } else {
                    val note = if (mended.lost > 0) Notice.Mended(mended.files, mended.lost) else null
                    Ending.Done(listOf(mended.file), mended.files, mended.file.length(), note)
                }
            },
            onEnd,
        )
    }

    /** Null when it cannot be read any more. */
    suspend fun facts(io: CoroutineDispatcher = Dispatchers.IO): Facts? {
        val contents =
            now.value.opened
                ?.inside
                ?.contents ?: return null
        val password = opening.password
        return withContext(io) {
            try {
                engines.archives.facts(contents, password)
            } catch (_: Problem) {
                null
            }
        }
    }
}

internal fun Made?.ending(note: Notice? = null): Ending =
    if (this == null) Ending.Stopped(0, emptyList()) else Ending.Done(files, count, weight, note)
