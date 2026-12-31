package com.cleanzip.app.desk

import com.cleanzip.app.engine.Extractor
import com.cleanzip.app.engine.Order
import com.cleanzip.app.engine.Outcome
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import java.io.File

/** Makes a job out of the open archive. */
internal class Extracting(
    private val now: MutableStateFlow<DeskState>,
    private val jobs: Jobs,
    private val extractor: Extractor,
    private val onEnd: (Job) -> Unit,
) {
    /** The new folder. It is kept here, because a question can come between. */
    var into: File? = null // why: each archive has another one

    /** False when nothing began. */
    fun begin(
        password: String?,
        isHugeFine: Boolean,
    ): Boolean {
        val opened = now.value.opened ?: return false
        val inside = opened.inside ?: return false
        val folder = into ?: return false
        if (jobs.all.value.any { it.isFor(opened.item) }) return false
        val plan = Plan(inside.contents, opened.chosen, folder, password)
        if (plan.isHuge && !isHugeFine) {
            now.ask(Question.Huge(plan.size))
            return false
        }
        now.update { it.copy(notice = null) }
        jobs.add(
            Job(0, JobKind.EXTRACT, opened.item, Work(plan.size), chosen = opened.chosen),
            { watcher ->
                val order = Order(plan.contents, plan.entries, plan.target, plan.password)
                extractor.extract(order, watcher).ending()
            },
            onEnd,
        )
        now.update { it.with(jobs.all.value) }
        return true
    }

    private fun Outcome.ending(): Ending {
        if (isStopped) return Ending.Stopped(files, listOf(folder).filter { it.isDirectory })
        val isWhole = broken.isEmpty() && refused.isEmpty()
        val partly = if (isWhole) null else Notice.Partly(broken.size, refused.size)
        return Ending.Done(listOf(folder), files, bytes, partly)
    }
}

/** The open archive shows this work itself. */
internal fun Job.isFor(archive: File) = needs(archive) && kind == JobKind.EXTRACT
