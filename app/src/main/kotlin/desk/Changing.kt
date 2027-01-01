package com.cleanfolder.app.desk

import com.cleanfolder.app.engine.Change
import com.cleanfolder.app.engine.Format
import com.cleanfolder.app.engine.Names
import com.cleanfolder.app.engine.Problem
import com.cleanfolder.app.engine.Recipe
import com.cleanfolder.app.engine.SafeName
import com.cleanfolder.app.engine.rename
import com.cleanfolder.app.files.Kind
import com.cleanfolder.app.opening.Faced
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import java.io.File

/** Adds files to an archive, deletes some in it, and gives it another name. */
class Changing internal constructor(
    private val now: MutableStateFlow<DeskState>,
    private val jobs: Jobs,
    private val opening: Opening,
    private val compressing: Compressing,
    private val engines: Engines,
    private val show: (File, String?) -> Unit,
    private val onEnd: (Job) -> Unit,
) {
    /** From now on files are chosen for the folder [into] of the open archive. */
    fun beginAdding(into: String) {
        val opened = now.value.opened ?: return
        val contents = opened.inside?.contents ?: return
        val adding = Adding(opened.item, contents, into, opening.password)
        opening.rest()
        compressing.begin()
        now.update { it.copy(adding = adding) }
    }

    /** What was chosen goes into the archive, which is shown again. */
    fun add() {
        val state = now.value
        val adding = state.adding ?: return
        val more = (state.picked.orEmpty() - adding.archive).toList().ifEmpty { return }
        show(adding.archive, adding.password)
        val change = Change(more = more, into = adding.into)
        if (adding.contents.format != null) return run(adding, change)
        askForCopy(adding, change)
    }

    /** Nothing goes in. The archive is shown again. */
    fun leave() {
        val adding = now.value.adding ?: return compressing.leave()
        show(adding.archive, adding.password)
    }

    /** It asks first, because there is no way back. */
    fun delete() {
        val opened = now.value.opened ?: return
        val contents = opened.inside?.contents ?: return
        if (opened.chosen.isEmpty()) return
        val from = Adding(opened.item, contents, "", opening.password)
        val change = Change(without = opened.chosen)
        if (contents.format == null) return askForCopy(from, change)
        val files = contents.files.filter { it.index in opened.chosen }
        val things = files.map { Faced(it.way.substringAfterLast('/'), Kind.of(it.way), file = null) }
        val size = files.sumOf { it.size ?: 0 }
        now.ask(
            Question.Delete(things, size, isForGood = true, archive = from.archive.name) {
                now.ask(null)
                run(from, change)
            },
        )
    }

    /**
     * [file] takes the place of the one with its name in the folder [into] of [archive], which has to be open.
     * [onDone] says if it is in.
     */
    internal fun put(
        archive: File,
        file: File,
        into: String,
        onDone: (Boolean) -> Unit,
    ) {
        val opened = now.value.opened?.takeIf { it.item == archive && it.work == null }
        val contents = opened?.inside?.contents ?: return onDone(false)
        val change = Change(more = listOf(file), into = into)
        run(Adding(archive, contents, into, opening.password), change, Notice.Saved(archive.name)) {
            onEnd(it)
            onDone(it.ending is Ending.Done)
        }
    }

    private fun askForCopy(
        from: Adding,
        change: Change,
    ) = now.ask(
        Question.Change(from.archive.name, isDeleting = change.without.isNotEmpty()) {
            now.ask(null)
            run(from, change)
        },
    )

    private fun run(
        from: Adding,
        change: Change,
        note: Notice = Notice.Changed(change.more.size, change.without.size),
        ended: (Job) -> Unit = onEnd,
    ) {
        opening.again = { run(Adding(from.archive, from.contents, from.into, opening.password), change, note, ended) }
        now.update { it.copy(notice = null) }
        val size = from.contents.size + change.more.sumOf { it.length() }
        if (from.contents.format == null) return copy(from, change, size)
        jobs.add(
            Job(0, JobKind.CHANGE, from.archive, Work(size)),
            { watcher ->
                val made = engines.changer.change(from.contents, from.password, change, watcher)
                if (made == null) {
                    Ending.Stopped(0, emptyList())
                } else {
                    Ending.Done(emptyList(), made.count, made.weight, note)
                }
            },
            ended,
        )
    }

    /** The archive cannot be changed, so a ZIP with the change is made beside it. */
    private fun copy(
        from: Adding,
        change: Change,
        size: Long,
    ) {
        val name = "${Names.folderFor(from.archive.name)}.${Format.ZIP.ending}"
        val target = SafeName.freeArchive(from.archive.resolveSibling(name))
        val password = from.password?.takeIf(Format.ZIP::takes)
        jobs.add(
            Job(0, JobKind.CONVERT, target, Work(size), from.archive),
            { watcher ->
                // Who locked it wants the copy locked too. A ZIP that anybody can open would be a bad surprise
                if (from.password != null && password == null) throw Problem.ZipPassword()
                val recipe = Recipe(change.more, target, Format.ZIP, password = password)
                engines.converter
                    .convert(from.contents, from.password, recipe, watcher, change.without, change.more, change.into)
                    .ending()
            },
            onEnd,
        )
    }

    /** The archive is shown again under its new name. */
    fun rename(name: String) {
        val archive = now.value.opened?.item ?: return
        val password = opening.password
        try {
            val new = rename(archive, name)
            if (new != archive) show(new, password)
        } catch (problem: Problem) {
            now.update { it.copy(notice = Notice.Failed(problem)) }
        }
    }
}
