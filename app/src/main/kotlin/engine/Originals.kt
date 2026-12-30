package com.cleanzip.app.engine

import java.io.File

/** Takes the original files away, when they are in the new archive for sure. */
internal class Originals(
    private val archives: Archives,
) {
    /** Only after the new archive was read again and every file in it is like its original. False: it was stopped. */
    fun delete(
        recipe: Recipe,
        things: List<Thing>,
        made: List<File>,
        progress: Progress,
    ): Boolean {
        val isWhole =
            try {
                val contents = archives.open(made.first(), recipe.password)
                Comparing(contents, things, recipe.password, progress).use {
                    archives.extract(contents, recipe.password, contents.files, it)
                    it.isWhole
                }
            } catch (_: Problem) {
                false
            }
        if (!isWhole) {
            made.forEach { it.delete() }
            if (progress.isStopped) return false
            throw Problem.NotMade()
        }
        things.filter { !it.isFolder && it.isUnchanged() }.forEach { it.file.delete() }
        // What came into a folder meanwhile is not in the archive. Such a folder is not empty, so it stays
        things.filter { it.isFolder }.asReversed().forEach { it.file.delete() }
        return true
    }
}

/** One stretch of a longer way. */
internal class Stretch(
    private val whole: Progress,
    private val from: Float,
    private val to: Float,
) : Progress {
    override val isStopped get() = whole.isStopped

    override fun onProgress(
        part: Float,
        reached: Int,
    ) = whole.onProgress(from + (to - from) * part, reached)
}
