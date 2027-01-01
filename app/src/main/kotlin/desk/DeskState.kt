package com.cleanfolder.app.desk

import android.graphics.Bitmap
import com.cleanfolder.app.engine.Answer
import com.cleanfolder.app.engine.Contents
import com.cleanfolder.app.files.Group
import com.cleanfolder.app.files.Item
import com.cleanfolder.app.files.Kind
import com.cleanfolder.app.files.Space
import com.cleanfolder.app.inside.Node
import com.cleanfolder.app.opening.Faced
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import java.io.File

/** Everything that the screens show. */
data class DeskState(
    /** Null: in front of all storages, or a [group] is shown. */
    val folder: File? = null,
    /** Null while it is read for the first time. */
    val items: List<Item>? = null,
    /** How full the storage is that [folder] lies in. */
    val space: Space? = null,
    val opened: Opened? = null,
    /** The files that are chosen to be compressed. Null: nobody is choosing. */
    val picked: Set<File>? = null,
    val jobs: List<Job> = emptyList(),
    /** What the person has to say now. */
    val asked: Question? = null,
    val notice: Notice? = null,
    /** What was made last. It is shown until the next touch. */
    val fresh: Fresh? = null,
    /** An archive is on its way from another app. */
    val coming: Coming? = null,
    /** One file is on its way out of the open archive, only to be seen, and then it is the [view]. */
    val taking: Coming? = null,
    val view: View? = null,
    /** Where an archive from another app lies, and then what came out of it. */
    val guest: File? = null,
    /** What is [picked] goes into this archive. Null: into a new one. */
    val adding: Adding? = null,
    /** What is [picked] goes into the safe folder. */
    val isHiding: Boolean = false,
    /** What is copied or moved. */
    val tray: Tray? = null,
    /** All files of one kind, in the place of a folder. */
    val group: Group? = null,
) {
    /** The own question goes before the one of a job. */
    val question get() = asked ?: jobs.firstNotNullOfOrNull { it.asks }

    /** Can be shown without the access to all files. */
    val isGuest get() = coming != null || (guest != null && folder?.startsWith(guest) == true)

    val pickedArchives get() =
        items.orEmpty().filter { it.kind == Kind.ARCHIVE && it.file in picked.orEmpty() }.map { it.file }

    /** How many files are ticked, in the folder or in the open archive. */
    val ticked get() = picked?.size ?: opened?.takeIf { it.work == null }?.chosen?.size ?: 0

    /** Files are looked for, in any folder. */
    val isGathering get() = adding != null || isHiding

    val isChoosing get() = picked != null || ticked > 0

    /** The job that runs or comes next. */
    val nextJob get() = jobs.firstOrNull { it.isOpen }
}

/** Files are chosen for the folder [into] of [archive]. */
class Adding(
    val archive: File,
    val contents: Contents,
    val into: String,
    val password: String?,
)

/** The new folder or archive with its parts, and the file that it stands beside. */
class Fresh(
    val made: List<File>,
    val beside: File,
    /** Files came out. Otherwise an archive was made. */
    val isFolder: Boolean = true,
) {
    val first get() = made.first()
}

/** The archive that is open in the list. */
data class Opened(
    /** The line that was tapped. The archive can start in another part. */
    val item: File,
    /** Null while it is read. */
    val inside: Inside? = null,
    val pictures: List<Shot> = emptyList(),
    /** The numbers of the chosen files. None: everything. */
    val chosen: Set<Int> = emptySet(),
    val work: Work? = null,
)

class Inside(
    val contents: Contents,
    val root: Node,
    /** Where a person starts to look. */
    val start: Node,
)

/** A small picture of the file with this number. */
class Shot(
    val index: Int,
    val picture: Bitmap,
)

sealed interface Question {
    class Password(
        val wasWrong: Boolean,
    ) : Question

    class SameName(
        val name: String,
        val answer: (Answer) -> Unit,
    ) : Question

    /** The archive cannot be changed, so a ZIP is made that has the change. */
    class Change(
        val name: String,
        val isDeleting: Boolean,
        val go: () -> Unit,
    ) : Question

    /** Files and folders, of the phone or of an [archive]. */
    class Delete(
        val things: List<Faced>,
        /** Of all of them. Null: nobody counted it, because a folder is one of them. */
        val size: Long? = null,
        /** There is no way back. Otherwise they go into the bin. */
        val isForGood: Boolean = false,
        /** The name of the one they are in. */
        val archive: String? = null,
        /** The other way, for who needs the room at once. Null: it is not offered. */
        val goForGood: (() -> Unit)? = null,
        val go: () -> Unit,
    ) : Question {
        val hasFolders get() = things.any { it.kind == Kind.FOLDER }
    }

    /** A small archive that becomes huge can fill the phone on purpose. */
    class Huge(
        val size: Long,
    ) : Question
}

internal fun MutableStateFlow<DeskState>.change(
    file: File,
    how: (Opened) -> Opened,
) = update { state ->
    val opened = state.opened
    if (opened?.item == file) state.copy(opened = how(opened)) else state
}

internal fun MutableStateFlow<DeskState>.ask(question: Question?) = update { it.copy(asked = question) }

/** The open archive and the tray show the job that is about them. A tray whose job was taken out goes, too. */
internal fun DeskState.with(jobs: List<Job>): DeskState {
    val tray = tray?.takeIf { it.job == null || jobs.any { job -> job.id == it.job } }
    val opened = opened ?: return copy(jobs = jobs, tray = tray)
    val job = jobs.find { it.isFor(opened.item) }
    return copy(jobs = jobs, tray = tray, opened = opened.copy(work = job?.work, chosen = job?.chosen ?: opened.chosen))
}
