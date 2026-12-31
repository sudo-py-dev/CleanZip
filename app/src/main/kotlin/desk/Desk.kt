package com.cleanzip.app.desk

import com.cleanzip.app.engine.Archives
import com.cleanzip.app.engine.Bin
import com.cleanzip.app.engine.Borrowed
import com.cleanzip.app.engine.Compressor
import com.cleanzip.app.engine.Drafts
import com.cleanzip.app.engine.Halves
import com.cleanzip.app.engine.Mover
import com.cleanzip.app.engine.PagePictures
import com.cleanzip.app.engine.Texts
import com.cleanzip.app.engine.Viewed
import com.cleanzip.app.files.Folders
import com.cleanzip.app.files.Installed
import com.cleanzip.app.files.Item
import com.cleanzip.app.files.Kind
import com.cleanzip.app.files.NothingInstalled
import com.cleanzip.app.inside.Node
import com.cleanzip.app.pdf.Pdf
import com.cleanzip.app.pdf.PhonePdf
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
    private val viewed: Viewed,
    halves: Halves,
    drafts: Drafts,
    val jobs: Jobs,
    scope: CoroutineScope,
    io: CoroutineDispatcher,
    /** This password opened this archive, and the person wants it to be kept. */
    onFits: (File, String) -> Unit = { _, _ -> },
    private val traces: Traces = Traces(),
    lastSpeed: LastSpeed = Forgotten,
    keptTray: KeptTray = NoTray,
    installed: Installed = NothingInstalled,
    pdfs: (File, String?) -> Pdf = PhonePdf::open,
    marks: Marks = NoMarks,
) {
    private val now = MutableStateFlow(DeskState())
    val state: StateFlow<DeskState> = now.asStateFlow()

    private val shelf = Shelf(folders, now, scope, io, ::enter)
    val visiting = Visiting(now, folders, borrowed, scope, io, ::show, shelf::read)
    private val opening = Opening(now, archives, borrowed, jobs, scope, io, visiting::leave, onFits, ::remember)
    private val after = After(now, jobs, opening, visiting, shelf, ::showMade)
    private val engines = Engines(archives, halves)
    private val extracting = Extracting(now, jobs, engines, after::ended, folders::besides)
    val compressing = Compressing(now, jobs, Compressor(archives, halves), after::ended)
    val tools = Tools(now, jobs, opening, engines, after::ended)
    val viewing = Viewing(now, opening, viewed, scope, io, ::showFound)
    val changing = Changing(now, jobs, opening, compressing, engines, ::show, after::ended)
    val writing = Writing(now, changing, Texts(halves), viewed, folders, drafts, scope, io, shelf::again)
    val reading = Reading(now, pdfs, marks, PagePictures(halves), viewed, folders, scope, io, shelf::again)
    private val bin = Bin(folders.storages)
    val picking = Picking(now, jobs, bin, after::ended, ::refresh, ::go, scope, io)
    val binning = Binning(now, jobs, bin, scope, io, after::ended)
    val carrying = Carrying(now, jobs, Mover(halves), keptTray, scope, io, after::ended)
    val filling = Filling(now, picking, folders, installed, scope, io)
    val showing = Showing(now, picking, carrying)
    val benchmark = Benchmarking(scope, io, lastSpeed)
    val finding = Finding(folders, scope, io)

    init {
        scope.launch { jobs.all.collect { all -> now.update { it.with(all) } } }
        scope.launch {
            withContext(io) { halves.clean().also { bin.clean() } }.lastOrNull()?.let { say(Notice.Unfinished(it)) }
        }
    }

    /** Where storage access was just given, or when the person comes back to the app. */
    fun refresh() = if (now.value.folder == null) enter(folders.home()) else shelf.again()

    fun go(folder: File?) {
        now.update { it.rested() }
        enter(folder)
    }

    /** Nobody asked for it, so what is told stays: it can say what was not finished, or that a card was pulled out. */
    private fun enter(folder: File?) {
        opening.close()
        now.update { it.copy(folder, items = null, picked = it.adding?.let { emptySet() }) }
        shelf.read(folder)
        if (folder != null && !folders.isGuest(folder)) traces.onFolder(folder)
    }

    private fun remember(place: File) {
        if (!folders.isGuest(place.parentFile)) traces.onPlace(place)
    }

    fun up() = go(now.value.folder?.let(folders::parentOf))

    /** The folder that the app begins with. */
    fun home() {
        compressing.leave()
        go(folders.home())
    }

    /** The start of the phone or the card. */
    fun top() = now.value.folder?.let { go(folders.storageOf(it)) }

    /** An archive that lies in a folder of the phone. Another app only pointed at it. */
    fun show(
        archive: File,
        password: String? = null,
    ) {
        visiting.stop()
        compressing.leave()
        go(archive.parentFile)
        opening.open(archive, password)
    }

    /** An archive, whatever its name says. It can come out of another one. */
    fun showFound(archive: File) =
        if (viewed.isIn(archive)) visiting.enter(archive, opening.password) else show(archive)

    /** Where the job put it. */
    fun showMade(job: Job) {
        val made = job.ending?.made?.firstOrNull() ?: return
        compressing.leave()
        go(if (job.kind == JobKind.EXTRACT) made else made.parentFile)
        if (job.kind == JobKind.EXTRACT) remember(made)
        now.tell(job)
    }

    /** False when there is nothing to go back from, and Android may close the screen. */
    fun back(): Boolean {
        when {
            now.value.picked != null || now.value.adding != null -> changing.leave()
            now.value.opened != null -> opening.close().also { visiting.leave() }
            folders.canGoUp(now.value.folder) -> up()
            else -> return false
        }
        return true
    }

    /** False when it is a file for another app. */
    fun tap(item: Item): Boolean {
        now.update { it.rested() }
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
    fun unlock(
        typed: String,
        keeps: Boolean = false,
    ) {
        opening.password = typed
        now.ask(null)
        val opened = now.value.opened ?: return
        if (keeps) opening.keep(opened.item, typed)
        opening.goOn(opened)
    }

    /** No password, no huge archive: back to the list. */
    fun leaveQuestion() {
        now.ask(null)
        if (now.value.opened?.inside == null) opening.close()
        visiting.leave()
    }

    /** All files of [node] at once, or none of them. */
    fun choose(node: Node) {
        val opened = now.value.opened?.takeIf { it.work == null } ?: return
        val files = node.files.toSet()
        val chosen = if (opened.chosen.containsAll(files)) opened.chosen - files else opened.chosen + files
        now.change(opened.item) { it.copy(chosen = chosen) }
    }

    fun chooseNone() = now.value.opened?.let { opened -> now.change(opened.item) { it.copy(chosen = emptySet()) } }

    /** What is chosen in the open archive, or the archives that are chosen in the list. */
    fun extract(course: Course = Course()) {
        if (now.value.opened == null) return extracting.beginAll(now.value.pickedArchives, course)
        extracting.course = course
        begin()
    }

    /** The person knows that it becomes huge. */
    fun allowHuge() = now.ask(null).also { opening.allow() }

    private fun begin() {
        opening.again = ::begin
        if (extracting.begin(opening.password)) opening.rest()
    }
}
