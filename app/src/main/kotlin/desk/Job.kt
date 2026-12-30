package com.cleanzip.app.desk

import com.cleanzip.app.engine.Problem
import java.io.File

enum class JobKind { EXTRACT, COMPRESS }

/** One archive that is taken apart or made. [file] is the archive. */
data class Job(
    val id: Long,
    val kind: JobKind,
    val file: File,
    val work: Work,
    /** What is made comes above this one in the list. */
    val beside: File = file,
    /** The numbers of the chosen files. None: everything. */
    val chosen: Set<Int> = emptySet(),
    /** It waits for this answer. */
    val asks: Question.SameName? = null,
    /** Null until it is over. */
    val ending: Ending? = null,
) {
    val isOpen get() = ending == null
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
        /** Out, but not all of it. */
        val partly: Notice.Partly? = null,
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
