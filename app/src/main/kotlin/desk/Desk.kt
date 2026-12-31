package com.cleanzip.app.desk

import com.cleanzip.app.engine.Archives
import com.cleanzip.app.engine.Borrowed
import com.cleanzip.app.engine.Compressor
import com.cleanzip.app.engine.Extractor
import com.cleanzip.app.engine.Halves
import com.cleanzip.app.engine.Names
import com.cleanzip.app.files.Folders
import com.cleanzip.app.files.Item
import com.cleanzip.app.files.Kind
import com.cleanzip.app.inside.Node
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/**
 * What a person does with folders and archives. It lives as long as the app, so work goes on when the screen turns or
 * closes. Every function is called on the main thread.
 */
class Desk(
    private val folders: Folders,
    archives: Archives,
    borrowed: Borrowed,
    halves: Halves,
    val jobs: Jobs,
    scope: CoroutineScope,
    io: CoroutineDispatcher,
) {
    private val now = MutableStateFlow(DeskState())
    val state: StateFlow<DeskState> = now.asStateFlow()

    private val shelf = Shelf(folders, now, scope, io, ::go)
    val visiting = Visiting(now, folders, borrowed, scope, io, ::show, shelf::read)
    private val opening = Opening(now, archives, borrowed, jobs, scope, io, visiting::leave)
    private val extracting = Extracting(now, jobs, Extractor(archives, halves), ::ended)
    val compressing = Compressing(now, jobs, Compressor(archives, halves), ::ended)

    val finding = Finding(folders, scope, io)

    init {
        scope.launch { jobs.all.collect { all -> now.update { it.with(all) } } }
        scope.launch {
            val name = withContext(io) { halves.clean() }.lastOrNull()
            if (name != null) say(Notice.Unfinished(name))
        }
    }

    /** Where storage access was just given, or when the person comes back to the app. */
    fun refresh() = if (now.value.folder == null) go(folders.start()) else shelf.read(now.value.folder)

    fun go(folder: File?) {
        opening.close()
        now.update {
            val picked = it.picked?.let { emptySet<File>() }
            it.copy(folder = folder, items = null, notice = null, fresh = null, picked = picked)
        }
        shelf.read(folder)
    }

    fun up() = go(now.value.folder?.let(folders::parentOf))

    /** The folder that the app begins with. */
    fun home() {
        compressing.leave()
        go(folders.start())
    }

    /** An archive that lies in a folder of the phone. Another app only pointed at it. */
    fun show(archive: File) {
        visiting.stop()
        compressing.leave()
        go(archive.parentFile)
        opening.open(archive)
    }

    /** Where the job put it. */
    fun showMade(job: Job) {
        val made = job.ending?.made?.firstOrNull() ?: return
        compressing.leave()
        go(if (job.kind == JobKind.EXTRACT) made else made.parentFile)
        now.tell(job)
    }

    /** False when there is nothing to go back from, and Android may close the screen. */
    fun back(): Boolean {
        val state = now.value
        when {
            state.picked != null -> compressing.leave()
            state.opened != null -> opening.close().also { visiting.leave() }
            folders.canGoUp(state.folder) -> up()
            else -> return false
        }
        return true
    }

    /** False when it is a file for another app. */
    fun tap(item: Item): Boolean {
        now.update { it.copy(notice = null, fresh = null) }
        when {
            item.isFolder -> go(item.file)
            now.value.picked != null -> compressing.turn(item.file)
            now.value.opened?.item == item.file -> opening.close().also { visiting.leave() }
            item.kind != Kind.ARCHIVE -> return false
            else -> opening.open(item.file)
        }
        return true
    }

    fun say(notice: Notice) = now.update { it.copy(notice = notice) }

    /** The person typed it. It is tried at once. */
    fun unlock(typed: String) {
        opening.password = typed
        now.ask(null)
        val opened = now.value.opened ?: return
        if (opened.inside == null) opening.look(opened.item) else begin(isHugeFine = true)
    }

    /** No password, no huge archive: back to the list. */
    fun leaveQuestion() {
        now.ask(null)
        if (now.value.opened?.inside == null) opening.close()
        visiting.leave()
    }

    /** All files of [node] at once, or none of them. */
    fun choose(node: Node) {
        val opened = now.value.opened ?: return
        if (opened.work != null) return
        val files = node.files.toSet()
        val chosen = if (opened.chosen.containsAll(files)) opened.chosen - files else opened.chosen + files
        now.change(opened.item) { it.copy(chosen = chosen) }
    }

    /** Into [place], or beside the archive. */
    fun extract(place: File? = null) {
        val item = now.value.opened?.item ?: return
        extracting.into = (place ?: folders.besides(item) ?: return).resolve(Names.folderFor(item.name))
        begin(isHugeFine = false)
    }

    fun extractHuge() {
        now.ask(null)
        begin(isHugeFine = true)
    }

    private fun begin(isHugeFine: Boolean) {
        if (extracting.begin(opening.password, isHugeFine)) opening.rest()
    }

    /** Some files can be there also when it gave up. Then the archive stays open for the next try. */
    private fun ended(job: Job) {
        val isInFront = job.kind == JobKind.EXTRACT && now.value.opened?.item == job.file
        val ending = job.ending
        if (ending is Ending.Failed && isInFront) {
            jobs.forget(job.id) // it is told right here, and the next try is a job of its own
            opening.failed(job.file, ending.problem)
        } else {
            if (isInFront) opening.close()
            if (isInFront && visiting.isOut(job)) {
                showMade(job) // the files themselves, because the archive is not beside them
            } else {
                now.tell(job)
                visiting.leave()
            }
            opening.letGo(job.file)
        }
        shelf.read(now.value.folder)
    }

    /** Stop, pressed in the question of a job. */
    fun stopAsking() {
        jobs.all.value
            .find { it.asks != null }
            ?.let { jobs.stop(it.id) }
    }

    /** The job of the open archive. */
    fun stop() {
        val archive = now.value.opened?.item ?: return
        jobs.all.value
            .find { it.isFor(archive) }
            ?.let { jobs.stop(it.id) }
    }
}
