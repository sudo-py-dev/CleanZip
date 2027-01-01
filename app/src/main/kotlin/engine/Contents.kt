package com.cleanfolder.app.engine

import java.io.File

/**
 * One file or folder inside an archive. [path] is as the archive says it, so never use it on the phone as it is.
 * [stored] is the name before [OldLetters] read it, and stays the same when other files leave the archive.
 */
class Entry(
    val index: Int,
    val path: String,
    val isFolder: Boolean,
    /** Null when the archive does not say it. */
    val size: Long?,
    val time: Long?,
    val isLocked: Boolean,
    private val stored: String = path,
) {
    /** Some archives write their folders with the other line. */
    val way get() = path.asWay()
    val storedWay get() = stored.asWay()

    private fun String.asWay() = replace('\\', '/').trim('/')
}

/** What is in an archive. [file] is the first part, [weight] the bytes of all parts, [missing] a part that is not there. */
class Contents(
    val file: File,
    val entries: List<Entry>,
    val weight: Long,
    val missing: String?,
    /** Files can be added and deleted. Otherwise a ZIP copy can be made that has the change. */
    val format: Format? = null,
) {
    private val stamp = file.length() to file.lastModified()

    /** Something else is there now under this name. */
    fun isOld() = stamp != file.length() to file.lastModified()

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

    /** A card with an older order takes no file of more than 4 GB. */
    class TooBig : Problem()

    class CannotRead(
        val name: String,
    ) : Problem()

    /** The new archive is not right, so it was removed. */
    class NotMade : Problem()

    /** Some files in the archive are broken, and the work needs all of them. */
    class HasBroken(
        val count: Int,
    ) : Problem()

    /** A small archive that becomes huge. It has to be looked at first. */
    class TooHuge(
        val size: Long,
    ) : Problem()

    /** So many files that no phone can show them. */
    class TooMany : Problem()

    /** A ZIP does not take the letters of this password. */
    class ZipPassword : Problem()

    /** The archive is another one than the person saw. */
    class Changed : Problem()

    /** All of it is in this folder already. */
    class SamePlace : Problem()

    /** Something else has this name. */
    class NameTaken : Problem()

    /** A memory card does not take it, or nobody could see the end of it. */
    class BadName : Problem()

    /** Longer than any page can show. */
    class TooLong : Problem()

    /** Only a machine understands what is in it. */
    class NoText(
        val name: String,
    ) : Problem()

    /** The old letters of the file do not have every sign that was written. */
    class OtherLetters : Problem()

    /** A folder cannot go into itself. */
    class IntoItself : Problem()
}

/** Why [file], which has [length] bytes now, cannot grow. [needed] is what was still to come. */
internal fun writeProblem(
    file: File,
    needed: Long,
    length: Long,
): Problem {
    val folder = file.absoluteFile.parentFile
    return when {
        folder?.isDirectory != true -> Problem.CannotWrite()
        folder.usableSpace < NEARLY_FULL -> Problem.NoSpace(needed.coerceAtLeast(NEARLY_FULL))
        length > MOST_ON_OLD_CARD - NEARLY_FULL -> Problem.TooBig()
        else -> Problem.CannotWrite()
    }
}

/** Less free space than this, and an error while writing means that the phone is full. */
internal const val NEARLY_FULL = 1_000_000L
internal const val MOST_ON_OLD_CARD = 4_294_967_295L
