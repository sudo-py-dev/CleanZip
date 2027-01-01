package com.cleanfolder.app.desk

import com.cleanfolder.app.engine.Origin
import com.cleanfolder.app.engine.Paper
import com.cleanfolder.app.files.TextKind
import com.cleanfolder.app.write.Script
import java.io.File

/** Where a text goes when it is saved. */
sealed interface Goal {
    /** Of what the person sees. */
    val name: String

    /** The text as it was read, for what is written and not saved. */
    val origin: Origin

    class OnPhone(
        val file: File,
        override val origin: Origin,
    ) : Goal {
        override val name get() = file.name
    }

    class InArchive(
        val archive: File,
        /** Trip/notes.txt */
        val way: String,
        /** Otherwise only a copy can be made. */
        val canSave: Boolean,
        override val origin: Origin,
    ) : Goal {
        override val name get() = way.substringAfterLast('/')
        val folder get() = way.substringBeforeLast('/', "")
    }
}

/** What has to be decided before a text is saved or left. */
enum class Doubt {
    /** Something is not saved. */
    LEAVING,

    /** Something else has changed the file meanwhile. */
    CHANGED,

    /** The letters of the file do not have all signs. */
    LETTERS,

    /** The archive around it is written again. */
    ARCHIVE,

    /** The archive cannot be changed. */
    COPY,
}

/** The text that is open. */
data class Written(
    /** What other apps get to see. It is as it was saved last. */
    val file: File,
    val goal: Goal,
    val kind: TextKind,
    val paper: Paper,
    val script: Script,
    /** The clean page. Otherwise the one to write. */
    val isReading: Boolean,
    val isSaving: Boolean = false,
    val doubt: Doubt? = null,
    /** Goes up with each change of [script], so that the screen looks at it again. */
    val pulse: Int = 0,
) {
    val isChanged = script.isChanged
    val canTurn get() = kind.hasReading && paper.canWrite
}
