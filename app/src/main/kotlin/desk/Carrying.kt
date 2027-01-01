package com.cleanfolder.app.desk

import com.cleanfolder.app.engine.Arrived
import com.cleanfolder.app.engine.Mover
import com.cleanfolder.app.engine.Trip
import com.cleanfolder.app.engine.Watcher
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/** Files that come along through the folders, until they are put down. */
data class Tray(
    val files: List<File>,
    val isMove: Boolean,
    /** How big all of it is. Null while it is counted. */
    val weight: Long? = null,
    /** The job that puts them down. Null: they still lie in here. */
    val job: Long? = null,
)

/** The tray outlives the app. */
interface KeptTray {
    var tray: Tray? // why: it is the store itself
}

/** For who does not want to keep it. */
internal object NoTray : KeptTray {
    override var tray: Tray? // why: the store asks for it
        get() = null
        set(_) = Unit
}

/** Copies and moves what is chosen: into the tray, through the folders, and down again. */
class Carrying internal constructor(
    private val now: MutableStateFlow<DeskState>,
    private val jobs: Jobs,
    private val mover: Mover,
    private val kept: KeptTray,
    private val scope: CoroutineScope,
    private val io: CoroutineDispatcher,
    private val onEnd: (Job) -> Unit,
) {
    init {
        kept.tray?.let(::carry)
    }

    /** Nothing happens to the files yet. */
    fun take(isMove: Boolean) {
        val picked = now.value.picked.orEmpty()
        // As they stand in the list
        val files =
            now.value.items
                .orEmpty()
                .map { it.file }
                .filter { it in picked }
        if (files.isNotEmpty()) take(files, isMove)
    }

    internal fun take(
        files: List<File>,
        isMove: Boolean,
    ) {
        now.update { it.rested().copy(picked = null) }
        carry(Tray(files, isMove))
        kept.tray = now.value.tray
    }

    private fun carry(tray: Tray) {
        now.update { it.copy(tray = tray) }
        scope.launch {
            val weight = withContext(io) { tray.files.sumOf(::weightOf) }
            now.update { state ->
                state.copy(tray = state.tray?.let { if (it.files == tray.files) it.copy(weight = weight) else it })
            }
        }
    }

    private fun weightOf(top: File) = top.walk().filter { it.isFile }.sumOf { it.length() }

    fun leave() {
        now.update { it.copy(tray = null) }
        kept.tray = null
    }

    /** Into the open folder. */
    fun put() {
        val state = now.value
        val tray = state.tray ?: return
        val into = state.folder?.takeIf { state.canPut } ?: return
        val kind = if (tray.isMove) JobKind.MOVE else JobKind.COPY
        run(tray, kind, into.resolve(tray.files.first().name), { mover.go(Trip(tray.files, into, tray.isMove), it) }) {
            Notice.Carried(it.files, it.left.size, tray.isMove)
        }
    }

    /** All that was moved goes back to where it was. */
    fun undo() {
        val state = now.value
        val tray = state.tray ?: return
        val steps = (state.trayJob?.ending as? Ending.Done)?.arrived?.steps?.ifEmpty { null } ?: return
        run(tray.copy(isMove = true), JobKind.MOVE, steps.last().from, { mover.back(steps, it) }) {
            Notice.Carried(it.files, it.left.size, isMove = true, isBack = true)
        }
    }

    private fun run(
        tray: Tray,
        kind: JobKind,
        file: File,
        work: (Watcher) -> Arrived,
        note: (Arrived) -> Notice.Carried,
    ) {
        kept.tray = null
        jobs.add(
            Job(0, kind, file, Work(tray.weight ?: 0)),
            { watcher ->
                val arrived = work(watcher)
                if (arrived.isStopped) {
                    Ending.Stopped(arrived.files, arrived.made)
                } else {
                    Ending.Done(arrived.made, arrived.files, arrived.bytes, note(arrived), arrived)
                }
            },
            { job -> ended(tray, job) },
        ) { id -> now.update { it.rested().copy(tray = tray.copy(job = id)).with(jobs.all.value) } }
    }

    private fun ended(
        tray: Tray,
        job: Job,
    ) {
        val isOurs = now.value.tray?.job == job.id
        if (isOurs && job.ending is Ending.Failed) {
            // The files are where they were, so the next try is one touch away
            now.update { it.copy(tray = tray.copy(job = null)) }
            kept.tray = now.value.tray
        }
        onEnd(job)
        if (!isOurs || job.ending is Ending.Failed) return
        val note = (job.ending as? Ending.Done)?.note as? Notice.Carried
        now.update { state ->
            if (note != null && note.left == 0 && !note.isBack) {
                // The tray says it itself, and has the way back
                state.copy(notice = state.notice.takeUnless { it === note })
            } else {
                state.copy(tray = null)
            }
        }
    }
}

/** The tray is with the person, on the way to a folder. */
val DeskState.isCarrying get() = tray != null && tray.job == null

/** Puts down what is in the tray, or did it last. */
internal val DeskState.trayJob get() = tray?.job?.let { id -> jobs.find { it.id == id } }

/** This folder can take what is in the tray. */
val DeskState.canPut: Boolean get() {
    val tray = tray?.takeIf { isCarrying } ?: return false
    val into = folder?.takeUnless { isGuest } ?: return false
    val isThere = tray.isMove && tray.files.all { it.parentFile == into }
    return !isThere && tray.files.none { "$into/".startsWith("$it/") }
}

/** The next touch: what was told and shown last is over. */
internal fun DeskState.rested() =
    copy(notice = null, fresh = null, tray = tray?.takeIf { isCarrying || trayJob?.isOpen == true })
