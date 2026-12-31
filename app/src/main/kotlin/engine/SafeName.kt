package com.cleanzip.app.engine

import java.io.File

/** An archive can come from anybody. Its names must never lead out of the chosen folder. */
object SafeName {
    private const val MOST_BYTES = 200 // why: a phone allows 255, and "Keep both" adds a number
    private const val MOST_IN_PATH = 3_800 // why: Android refuses more than 4096
    private val forbidden = Regex("[\\x00-\\x1F\\x7F:*?\"<>|/\\\\]")

    /** The place of [path] below [folder], or null when it wants to go somewhere else. */
    fun placeIn(
        folder: File,
        path: String,
    ): File? {
        val steps = path.split('/', '\\').filter { it.isNotEmpty() && it != "." }
        if (steps.isEmpty() || steps.any { it.trim() == ".." }) return null
        val place = steps.fold(folder) { place, step -> place.resolve(of(step)) }
        return place.takeIf { it.path.toByteArray().size <= MOST_IN_PATH }
    }

    /** A name that a memory card takes too. */
    fun of(name: String): String {
        val clean = name.replace(forbidden, "_").trimEnd('.', ' ')
        if (clean.isEmpty()) return "_"
        if (clean.toByteArray().size <= MOST_BYTES) return clean
        val ending =
            clean
                .substringAfterLast('.', "")
                .takeIf { it.length in 1..10 }
                ?.let { ".$it" }
                .orEmpty()
        return shorten(clean.removeSuffix(ending), MOST_BYTES - ending.toByteArray().size) + ending
    }

    /** Never cuts a sign into two halves. */
    private fun shorten(
        text: String,
        most: Int,
    ): String {
        val ends = generateSequence(0) { at -> if (at < text.length) text.offsetByCodePoints(at, 1) else null }
        return text.substring(0, ends.takeWhile { text.substring(0, it).toByteArray().size <= most }.last())
    }

    /** Trip.txt becomes Trip (2).txt, the first number that is free. */
    fun free(file: File): File = free(file) { it.exists() }

    /** The same for an archive, which can also be there in parts. */
    fun freeArchive(file: File): File = free(file) { it.exists() || partOf(it, 1).exists() }

    private fun free(
        file: File,
        isTaken: (File) -> Boolean,
    ): File {
        if (!isTaken(file)) return file
        val ending = file.extension.let { if (it.isEmpty() || file.name.startsWith(".$it")) "" else ".$it" }
        val bare = file.name.removeSuffix(ending)
        return generateSequence(2) { it + 1 }.map { file.resolveSibling("$bare ($it)$ending") }.first { !isTaken(it) }
    }
}
