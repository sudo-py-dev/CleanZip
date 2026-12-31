package com.cleanzip.app.desk

import android.graphics.Bitmap
import com.cleanzip.app.engine.Answer
import com.cleanzip.app.engine.Contents
import com.cleanzip.app.engine.Problem
import com.cleanzip.app.files.Item
import com.cleanzip.app.inside.Node
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import java.io.File

/** Everything that the screens show. */
data class DeskState(
    /** Null: in front of all storages. */
    val folder: File? = null,
    /** Null while it is read for the first time. */
    val items: List<Item>? = null,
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
    /** Where an archive from another app lies, and then what came out of it. */
    val guest: File? = null,
    /** What is [picked] goes into this archive. Null: into a new one. */
    val adding: Adding? = null,
) {
    /** The own question goes before the one of a job. */
    val question get() = asked ?: jobs.firstNotNullOfOrNull { it.asks }

    /** Can be shown without the access to all files. */
    val isGuest get() = coming != null || (guest != null && folder?.startsWith(guest) == true)

    /** The job that runs or comes next, unless it is seen in the open archive already. */
    val otherJob get() = jobs.firstOrNull { it.isOpen && !(opened != null && it.isFor(opened.item)) }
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

    /** Files go into an archive or out of it, and then there is no way back. */
    class Change(
        val name: String,
        val adds: Int,
        val deletes: Int,
        /** The archive cannot be changed, so a ZIP is made that has the change. */
        val isCopy: Boolean,
        val go: () -> Unit,
    ) : Question

    /** A small archive that becomes huge can fill the phone on purpose. */
    class Huge(
        val size: Long,
    ) : Question
}

/** One line for the person, until the next touch. */
sealed interface Notice {
    /** [name] is of the archive, when it is not in front of the person. */
    class Failed(
        val problem: Problem,
        val name: String? = null,
    ) : Notice

    /** It is out, but not all of it. */
    class Partly(
        val broken: Int,
        val refused: Int,
    ) : Notice

    class Stopped(
        val files: Int,
    ) : Notice

    /** [broken] of [files] are. */
    class Tested(
        val name: String,
        val files: Int,
        val broken: Int,
    ) : Notice

    /** A ZIP was repaired, but [lost] files were too broken. */
    class Mended(
        val files: Int,
        val lost: Int,
    ) : Notice

    class Changed(
        val added: Int,
        val deleted: Int,
    ) : Notice

    /** The phone or the app ended while it worked. */
    class Unfinished(
        val name: String,
    ) : Notice

    data object NoApp : Notice

    data object WrongPlace : Notice
}

internal fun MutableStateFlow<DeskState>.change(
    file: File,
    how: (Opened) -> Opened,
) = update { state ->
    val opened = state.opened
    if (opened?.item == file) state.copy(opened = how(opened)) else state
}

internal fun MutableStateFlow<DeskState>.ask(question: Question?) = update { it.copy(asked = question) }

/** The open archive shows the job that is about it. */
internal fun DeskState.with(jobs: List<Job>): DeskState {
    val opened = opened ?: return copy(jobs = jobs)
    val job = jobs.find { it.isFor(opened.item) }
    return copy(jobs = jobs, opened = opened.copy(work = job?.work, chosen = job?.chosen ?: opened.chosen))
}
