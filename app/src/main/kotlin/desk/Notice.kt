package com.cleanfolder.app.desk

import com.cleanfolder.app.engine.Problem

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
        /** What could be read of the broken ones is there. */
        val isKept: Boolean = false,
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

    /** Files of the phone. [left] could not be. */
    class Deleted(
        val files: Int,
        val left: Int,
        /** They wait there. Otherwise there is no way back. */
        val isInBin: Boolean,
    ) : Notice

    /** Out of the bin. [left] are still in it. */
    class PutBack(
        val files: Int,
        val left: Int,
    ) : Notice

    /** Into the safe folder. [left] could not be, and are still where they were. */
    class Hidden(
        val files: Int,
        val left: Int,
    ) : Notice

    /** Another password or rescue code opens the safe folder now, or the finger does. */
    data object LockChanged : Notice

    /** Something in the safe folder that this app cannot show. */
    data object TakeOutFirst : Notice

    /** Files were moved or copied. [left] could not be, or are still at their old place too. */
    class Carried(
        val files: Int,
        val left: Int,
        val isMove: Boolean,
        /** Undo. */
        val isBack: Boolean = false,
    ) : Notice

    /** The phone or the app ended while it worked. */
    class Unfinished(
        val name: String,
    ) : Notice

    /** A text is in the file or archive with this name. */
    class Saved(
        val name: String,
    ) : Notice

    /** A new file, beside the one that is open. */
    data class SavedAs(
        val name: String,
    ) : Notice

    /** Its password could not be asked for on this Android. */
    data object LockedPdf : Notice

    /** A file of Word, Excel or PowerPoint with a password. Nobody here can open it. */
    data object LockedOffice : Notice

    /** Of an old PowerPoint file only the words are shown. */
    data object OnlyWords : Notice

    /** What was written before the app ended is on the page again. */
    data object Restored : Notice

    /** So many letters that no other app could take them. */
    data object TooMuch : Notice

    /** Android cleared the cache of all apps. */
    class Freed(
        val bytes: Long,
    ) : Notice

    data object NoApp : Notice

    /** The button needs something that is chosen. */
    data object TickFirst : Notice

    /** It is lent, or still read. */
    data object CannotChange : Notice

    data object WrongPlace : Notice
}
