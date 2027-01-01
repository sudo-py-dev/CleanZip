package com.cleanfolder.app.desk

import com.cleanfolder.app.engine.Archives
import com.cleanfolder.app.engine.Bin
import com.cleanfolder.app.engine.Borrowed
import com.cleanfolder.app.engine.Compressor
import com.cleanfolder.app.engine.Drafts
import com.cleanfolder.app.engine.Halves
import com.cleanfolder.app.engine.Mover
import com.cleanfolder.app.engine.PagePictures
import com.cleanfolder.app.engine.Safe
import com.cleanfolder.app.engine.Texts
import com.cleanfolder.app.engine.Viewed
import com.cleanfolder.app.files.Folders
import com.cleanfolder.app.files.Group
import com.cleanfolder.app.files.Installed
import com.cleanfolder.app.files.Item
import com.cleanfolder.app.files.Kind
import com.cleanfolder.app.files.NothingInstalled
import com.cleanfolder.app.passwords.Finger
import com.cleanfolder.app.passwords.NoFinger
import com.cleanfolder.app.pdf.Pdf
import com.cleanfolder.app.pdf.PhonePdf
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
    /** This password opened an archive, and is to be kept. */
    onFits: (File, String) -> Unit = { _, _ -> },
    private val traces: Traces = Traces(),
    lastSpeed: LastSpeed = Forgotten,
    keptTray: KeptTray = NoTray,
    keptHome: KeptHome = NoHome,
    installed: Installed = NothingInstalled,
    pdfs: (File, String?) -> Pdf = PhonePdf::open,
    marks: Marks = NoMarks,
    safe: Safe = Safe(folders.storages, halves),
    finger: Finger = NoFinger,
) {
    private val now = MutableStateFlow(DeskState())
    val state: StateFlow<DeskState> = now.asStateFlow()
    private val shelf = Shelf(folders, now, scope, io, ::enter)
    val visiting = Visiting(now, folders, borrowed, scope, io, ::show, shelf::again)
    private val opening = Opening(now, archives, borrowed, jobs, scope, io, visiting::leave, onFits, ::remember)
    val answering = Answering(now, opening, visiting)
    private val after = After(now, jobs, opening, visiting, shelf, ::showMade)
    private val engines = Engines(archives, halves)
    private val extracting = Extracting(now, jobs, engines, after::ended, folders::besides)
    val compressing = Compressing(now, jobs, Compressor(archives, halves), after::ended)
    val tools = Tools(now, jobs, opening, engines, after::ended)
    val viewing = Viewing(now, opening, viewed, scope, io, ::showFound)
    val choosing = Choosing(now)
    val changing = Changing(now, jobs, opening, compressing, engines, ::show, after::ended)
    val writing = Writing(now, changing, Texts(halves), viewed, folders, drafts, scope, io, shelf::again)
    val reading = Reading(now, pdfs, marks, PagePictures(halves), viewed, folders, scope, io, shelf::again)
    val studying = Studying(now, marks, viewed, scope, io, reading::show)
    private val bin = Bin(folders.storages)
    val picking = Picking(now, jobs, bin, after::ended, ::refresh, ::go, scope, io)
    val binning = Binning(now, jobs, bin, scope, io, after::ended)
    val carrying = Carrying(now, jobs, Mover(halves), keptTray, scope, io, after::ended)
    val filling = Filling(now, picking, folders, installed, scope, io)
    val clearing = Clearing(now, folders, scope, io, filling::again)
    val homing = Homing(folders, filling, installed, keptHome, scope, io)
    val showing = Showing(now, picking, carrying)
    val guarding = Guarding(now, jobs, safe, finger, viewed, scope, io, after::ended, { closeViews() })
    val benchmark = Benchmarking(scope, io, lastSpeed)
    val finding = Finding(folders, scope, io)

    init {
        scope.launch { jobs.all.collect { all -> now.update { it.with(all) } } }
        scope.launch {
            val halfDone = withContext(io) { halves.clean().also { bin.clean() }.also { safe.clean() } }
            halfDone.lastOrNull()?.let { say(Notice.Unfinished(it)) }
        }
    }

    /** Where storage access was just given, or when the person comes back to the app. */
    fun refresh() = if (now.value.run { folder == null && group == null }) enter(folders.start()) else shelf.again()

    fun go(folder: File?) {
        now.update { it.rested() }
        enter(folder)
    }

    /** All files of this kind, wherever they are. */
    fun go(group: Group) {
        now.update { it.rested() }
        enter(null, group)
    }

    /** They want a folder next. In a list of files from everywhere there is none, so it begins on top of the phone. */
    fun take(isMove: Boolean) {
        carrying.take(isMove)
        if (now.value.group != null) folders.storages().firstOrNull()?.let(::go)
    }

    /** Nobody asked for it, so what is told stays: it can say what was not finished, or that a card was pulled out. */
    private fun enter(
        folder: File?,
        group: Group? = null,
    ) {
        opening.close()
        now.update { it.copy(folder, items = null, picked = if (it.isGathering) emptySet() else null, group = group) }
        shelf.again()
    }

    private fun remember(place: File) {
        if (!folders.isGuest(place.parentFile)) traces.onPlace(place)
    }

    fun up() = go(now.value.folder?.let(folders::parentOf))

    /** Where most archives are. */
    fun start() = compressing.leave().also { go(folders.start()) }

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

    /** False when there is nothing to go back from. While files are chosen for the safe folder it walks as always. */
    fun back(): Boolean {
        when {
            now.value.isHiding && folders.canGoUp(now.value.folder) -> up()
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

    /** What is chosen in the open archive, or the archives that are chosen in the list. */
    fun extract(course: Course = Course()) {
        if (now.value.opened == null) return extracting.beginAll(now.value.pickedArchives, course)
        extracting.course = course
        begin()
    }

    private fun begin() {
        opening.again = ::begin
        if (extracting.begin(opening.password)) opening.rest()
    }
}
