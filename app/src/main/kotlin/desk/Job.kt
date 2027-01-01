package com.cleanfolder.app.desk

import com.cleanfolder.app.engine.Arrived
import com.cleanfolder.app.engine.Problem
import java.io.File

enum class JobKind { EXTRACT, COMPRESS, TEST, CONVERT, REPAIR, CHANGE, DELETE, MOVE, COPY, HIDE, UNHIDE }

/** Work with one archive. [file] is the archive that is read or made. */
data class Job(
    val id: Long,
    val kind: JobKind,
    val file: File,
    val work: Work,
    /** What is made comes above this one in the list. */
    val beside: File = file,
    /** The numbers of the chosen files. None: everything. */
    val chosen: Set<Int> = emptySet(),
    /** What came out is shown as soon as it is there. */
    val showsFiles: Boolean = false,
    /** It waits for this answer. */
    val asks: Question.SameName? = null,
    /** It is about files that nobody has to know of. */
    val isSecret: Boolean = false,
    /** Null until it is over. */
    val ending: Ending? = null,
) {
    val isOpen get() = ending == null

    val isCarrying get() = kind == JobKind.MOVE || kind == JobKind.COPY

    /** The archive that it reads. Null when it makes one out of files. */
    val archive: File? get() =
        when (kind) {
            JobKind.COMPRESS, JobKind.DELETE, JobKind.MOVE, JobKind.COPY, JobKind.HIDE, JobKind.UNHIDE -> null
            JobKind.CONVERT, JobKind.REPAIR -> beside
            JobKind.EXTRACT, JobKind.TEST, JobKind.CHANGE -> file
        }

    /** It still needs [archive] as it is. */
    fun needs(archive: File) = isOpen && this.archive == archive
}

data class Work(
    val size: Long,
    val part: Float = 0f,
    /** The number of the file it is at. */
    val reached: Int = 0,
    val secondsLeft: Int? = null,
    /** Another job is before it. */
    val isWaiting: Boolean = false,
)

sealed interface Ending {
    /** The new folder, or the new archive with all of its parts. */
    val made: List<File>

    class Done(
        override val made: List<File>,
        val files: Int,
        val bytes: Long,
        /** What else there is to say, such as files that are broken. */
        val note: Notice? = null,
        /** Files were moved or copied. */
        val arrived: Arrived? = null,
    ) : Ending

    /** So many finished files are there. */
    class Stopped(
        val files: Int,
        override val made: List<File>,
    ) : Ending

    class Failed(
        val problem: Problem,
    ) : Ending {
        override val made = emptyList<File>()
    }
}
