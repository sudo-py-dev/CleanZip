package com.cleanfolder.app.engine

import java.io.File

/**
 * How much an archive may become. Some are made to fill a phone, and what they say about their size can be a lie. So the
 * bytes that really come out are counted too. [most] is all that may come without asking the person.
 */
internal class Limit(
    private val most: Long,
    private val folder: File,
) {
    // why: it counts while the bytes come
    private var came = 0L
    private var nextLook = LOOK

    /** Before the work: does what the archive says fit? */
    fun problemWith(size: Long): Problem? {
        val free = generateSequence(folder) { it.absoluteFile.parentFile }.firstOrNull { it.isDirectory }?.usableSpace
        val missing = if (free == null) 0 else size + reserveFor(size) - free
        return when {
            missing > 0 -> Problem.NoSpace(missing)
            size > most -> Problem.TooHuge(size)
            else -> null
        }
    }

    /** While it works: so many bytes more. Null as long as it may go on. */
    fun after(count: Int): Problem? {
        came += count
        if (came > most) return Problem.TooHuge(came)
        if (came < nextLook) return null
        nextLook = came + LOOK
        val missing = RESERVE - folder.usableSpace
        return if (missing > 0) Problem.NoSpace(missing) else null
    }

    companion object {
        /** So much from so little is no usual archive. */
        const val MOST_TIMES = 100
        const val FREELY = 1_000_000_000L

        // A phone that is full to the last byte does not work any more. A small file may always come
        private const val RESERVE = 100_000_000L
        private const val LOOK = 16_000_000L

        fun reserveFor(size: Long) = if (size < LOOK) 0 else RESERVE
    }
}

/** A made-up size can be below zero, or so big that two of them are too much for a number. No phone has so much. */
internal fun sane(size: Long): Long = if (size in 0..MOST_SANE) size else MOST_SANE

private const val MOST_SANE = 1L shl 43
