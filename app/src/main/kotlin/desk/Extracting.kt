package com.cleanzip.app.desk

import com.cleanzip.app.engine.Extractor
import com.cleanzip.app.engine.Manner
import com.cleanzip.app.engine.Names
import com.cleanzip.app.engine.Order
import com.cleanzip.app.engine.Outcome
import com.cleanzip.app.engine.Problem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import java.io.File

/** Where files go, and how. */
data class Course(
    /** Null: beside the archive. */
    val place: File? = null,
    /** Trip.rar goes into a new folder Trip there. */
    val hasOwnFolder: Boolean = true,
    /** The person sees the files as soon as they are out. */
    val showsFiles: Boolean = false,
    val manner: Manner = Manner(),
) {
    /** For the files of [archive]. Null when there is no place at all. */
    fun folderFor(
        archive: File,
        besides: (File) -> File?,
    ): File? {
        val into = place ?: besides(archive) ?: return null
        return if (hasOwnFolder) into.resolve(Names.folderFor(archive.name)) else into
    }
}

/** Makes jobs out of the open archive, or out of those that are chosen in the list. */
internal class Extracting(
    private val now: MutableStateFlow<DeskState>,
    private val jobs: Jobs,
    private val engines: Engines,
    private val onEnd: (Job) -> Unit,
    /** Where the files of an archive go when nobody says something else. */
    private val besides: (File) -> File?,
) {
    private val extractor = Extractor(engines.archives, engines.halves)

    /** It is kept here, because a question can come between. */
    var course = Course() // why: each archive has another one

    /** False when nothing began. */
    fun begin(
        password: String?,
        isHugeFine: Boolean,
    ): Boolean {
        val opened = now.value.opened ?: return false
        val inside = opened.inside ?: return false
        val folder = course.folderFor(opened.item, besides) ?: return false
        if (jobs.all.value.any { it.isFor(opened.item) }) return false
        val plan = Plan(inside.contents, opened.chosen, folder, password)
        if (plan.isHuge && !isHugeFine) {
            now.ask(Question.Huge(plan.size))
            return false
        }
        now.update { it.copy(notice = null) }
        add(Job(0, JobKind.EXTRACT, opened.item, Work(plan.size), chosen = opened.chosen), course) { plan }
        return true
    }

    /** One after the other, each as a job of its own. */
    fun beginAll(
        archives: List<File>,
        course: Course,
    ) {
        now.update { it.copy(notice = null, picked = null) }
        val each = course.copy(showsFiles = course.showsFiles && archives.size == 1)
        archives.forEach { archive ->
            val folder = each.folderFor(archive, besides) ?: return@forEach
            add(Job(0, JobKind.EXTRACT, archive, Work(archive.length())), each) {
                val contents = engines.archives.open(Names.firstPart(archive))
                // Nobody has seen how big it becomes
                Plan(contents, emptySet(), folder, null).also { if (it.isHuge) throw Problem.TooHuge(it.size) }
            }
        }
    }

    private fun add(
        job: Job,
        course: Course,
        planOf: () -> Plan,
    ) {
        jobs.add(
            job.copy(showsFiles = course.showsFiles),
            { watcher ->
                val plan = planOf()
                val order = Order(plan.contents, plan.entries, plan.target, plan.password, course.manner)
                extractor.extract(order, watcher).ending(course.manner.keepsBroken)
            },
            onEnd,
        )
        now.update { it.with(jobs.all.value) }
    }

    private fun Outcome.ending(keepsBroken: Boolean): Ending {
        if (isStopped) return Ending.Stopped(files, listOf(folder).filter { it.isDirectory })
        val isWhole = broken.isEmpty() && refused.isEmpty()
        val partly = if (isWhole) null else Notice.Partly(broken.size, refused.size, keepsBroken)
        return Ending.Done(listOf(folder), files, bytes, partly)
    }
}

/** The open archive shows this work itself. */
internal fun Job.isFor(archive: File) = needs(archive) && kind == JobKind.EXTRACT
