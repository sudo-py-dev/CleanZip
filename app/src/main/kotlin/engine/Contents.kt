package com.cleanzip.app.engine

import java.io.File

/** One file or folder inside an archive. [path] is as the archive says it, so never use it on the phone as it is. */
class Entry(
    val index: Int,
    val path: String,
    val isFolder: Boolean,
    /** Null when the archive does not say it. */
    val size: Long?,
    val time: Long?,
    val isLocked: Boolean,
)

/** What is in an archive. [file] is the first part, [weight] the bytes of all parts, [missing] a part that is not there. */
class Contents(
    val file: File,
    val entries: List<Entry>,
    val weight: Long,
    val missing: String?,
) {
    val files = entries.filter { !it.isFolder }
    val size = files.sumOf { it.size ?: 0 }
    val isLocked = files.any { it.isLocked }
}

/** Why it did not work, so that the screen can say it in the person's language. */
sealed class Problem : Exception() {
    class NeedsPassword : Problem()

    class WrongPassword : Problem()

    /** Not an archive, or its list of files is broken. */
    class Unreadable : Problem()

    class MissingPart(
        val name: String,
    ) : Problem()

    class NoSpace(
        val missing: Long,
    ) : Problem()

    /** The folder cannot be written, as on a card that is locked. */
    class CannotWrite : Problem()
}
