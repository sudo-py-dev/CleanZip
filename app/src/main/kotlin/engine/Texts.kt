package com.cleanfolder.app.engine

import java.io.File
import java.io.FileOutputStream
import java.io.IOException

/** A text as it lies in its file. [text] has only "\n" at the end of a line, unless the file mixes its line ends. */
class Paper(
    val text: String,
    internal val letters: Letters = Letters.usual,
    internal val lineEnd: String = "\n",
    val stamp: Stamp = Stamp(0, 0),
    /** Whoever opened it may only read. */
    val isFixed: Boolean = false,
) {
    /** A person can write in it. In a longer one every letter would come late. */
    val canWrite = !isFixed && text.length <= MOST_TO_WRITE && longestLine(text) <= MOST_IN_LINE

    fun fixed() = Paper(text, letters, lineEnd, stamp, isFixed = true)

    companion object {
        const val MOST_TO_WRITE = 300_000
        const val MOST_IN_LINE = 20_000

        private fun longestLine(text: String) = text.splitToSequence('\n').maxOf { it.length }
    }
}

/** Another one means that something else has changed the file. */
data class Stamp(
    val length: Long,
    val time: Long,
) {
    constructor(file: File) : this(file.length(), file.lastModified())
}

/** Reads a text, and writes it back without ever leaving half of it. */
class Texts(
    private val halves: Halves,
) {
    /** Throws a [Problem]: it is no text, or too long for any page. */
    fun read(file: File): Paper {
        if (file.length() > MOST_TO_READ) throw Problem.TooLong()
        val stamp = Stamp(file)
        val bytes =
            try {
                file.readBytes()
            } catch (_: IOException) {
                throw Problem.CannotRead(file.name)
            }
        val (text, letters) = Letters.read(bytes) ?: throw Problem.NoText(file.name)
        val hasLongEnds = "\r\n" in text && !loneEnd.containsMatchIn(text)
        return if (hasLongEnds) {
            Paper(text.replace("\r\n", "\n"), letters, "\r\n", stamp)
        } else {
            Paper(text, letters, "\n", stamp)
        }
    }

    /**
     * Puts [text] in the place of what [paper] was. It is written beside the file and read back first.
     * Throws a [Problem], and then the file is as before.
     */
    fun write(
        file: File,
        text: String,
        paper: Paper,
        /** The person knows that something else has changed it. */
        isForced: Boolean = false,
        /** The person knows that the old letters do not have all signs. */
        isWide: Boolean = false,
    ): Paper {
        if (!isForced && Stamp(file) != paper.stamp) throw Problem.Changed()
        val letters = if (isWide) Letters.usual else paper.letters
        val bytes = letters.write(text.replace("\n", paper.lineEnd)) ?: throw Problem.OtherLetters()
        val folder = file.absoluteFile.parentFile ?: throw Problem.CannotWrite()
        if (folder.usableSpace < bytes.size) throw Problem.NoSpace(bytes.size - folder.usableSpace)
        val half = halves.begin(folder, file.name)
        try {
            FileOutputStream(half).use {
                it.write(bytes)
                it.fd.sync()
            }
            if (!half.readBytes().contentEquals(bytes)) throw Problem.CannotWrite()
            // The last look, as late as it can be
            if (!isForced && Stamp(file) != paper.stamp) throw Problem.Changed()
            if (!half.renameTo(file)) throw Problem.CannotWrite()
        } catch (_: IOException) {
            throw writeProblem(half, bytes.size.toLong(), half.length())
        } finally {
            halves.end(half)
        }
        return Paper(text, letters, paper.lineEnd, Stamp(file))
    }

    /** Beside [file] or, when that name is taken, under one with a number. Gives the place and the text in it. */
    fun writeNew(
        file: File,
        text: String,
        paper: Paper,
    ): Pair<File, Paper> {
        val place = SafeName.free(file)
        val new = Paper(paper.text, paper.letters, paper.lineEnd, Stamp(place))
        return try {
            place to write(place, text, new)
        } catch (_: Problem.OtherLetters) {
            place to write(place, text, new, isWide = true)
        }
    }

    private companion object {
        const val MOST_TO_READ = 16_000_000L

        /** A line end of one sign, in a file that has the long ones too. */
        val loneEnd = Regex("(?<!\r)\n|\r(?!\n)")
    }
}
