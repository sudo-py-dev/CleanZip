package com.cleanzip.app.engine

import java.io.File

enum class Choice { REPLACE, SKIP, KEEP_BOTH }

class Answer(
    val choice: Choice,
    val isForAll: Boolean,
)

/** Hears how far the work is, and can end it. */
interface Progress {
    val isStopped: Boolean

    /** [part] from 0 to 1 of all bytes. [reached] is the number of the file it is at. */
    fun onProgress(
        part: Float,
        reached: Int,
    )
}

/** Is asked too, on the thread of the work, so it may wait for a person. */
interface Watcher : Progress {
    fun sameName(file: File): Answer
}

/** What to unpack. [chosen] are the files, [target] the folder that they go into. */
class Order(
    val contents: Contents,
    val chosen: List<Entry>,
    val target: File,
    val password: String?,
    val manner: Manner = Manner(),
)

/** How it ended. The names are of files that are not on the phone now. */
class Outcome(
    val folder: File,
    val files: Int,
    val bytes: Long,
    val broken: List<String>,
    val refused: List<String>,
    val isStopped: Boolean,
)

class Extractor(
    private val archives: Archives,
    private val halves: Halves,
) {
    /** Throws a [Problem]. What was finished before it stays, a half file never does. */
    fun extract(
        order: Order,
        watcher: Watcher,
    ): Outcome {
        check(order)
        val roots = folderFor(order)
        val half = halves.begin(roots, order.contents.file.name)
        val unpacker = Unpacker(order, roots, half, watcher)
        val problem =
            try {
                archives.extract(order.contents, order.password, order.chosen, unpacker)
                unpacker.lookForLost()
                null
            } catch (problem: Problem) {
                problem
            } catch (_: Enough) {
                null // it left its reason
            } finally {
                unpacker.close()
                halves.end(half)
            }
        // Without all parts nearly everything ends broken. The part is the reason, not the files
        val isBroken = problem != null || unpacker.hasBroken
        val missing =
            order.contents.missing
                .takeIf { isBroken }
                ?.let(Problem::MissingPart)
        val reason = unpacker.problem ?: missing ?: problem
        if (watcher.isStopped || reason != null) unpacker.removeEmptyFolders()
        if (reason != null && !watcher.isStopped) throw reason
        return unpacker.outcome()
    }

    private fun check(order: Order) {
        if (order.password == null && order.chosen.any { it.isLocked }) throw Problem.NeedsPassword()
        val free =
            generateSequence(order.target) { it.parentFile }.firstOrNull { it.isDirectory }?.usableSpace ?: return
        val needed = order.chosen.sumOf { it.size ?: 0 }
        if (needed > free) throw Problem.NoSpace(needed - free)
    }

    /** Trip.rar often holds one folder Trip. Then its files go into Trip, and not into Trip/Trip. */
    private fun folderFor(order: Order): File {
        if (order.manner.isFlat) return order.target
        val top =
            order.contents.entries
                .map { it.path.split('/', '\\').first() }
                .distinct()
                .singleOrNull()
        val hasFolder = order.contents.files.none { it.path == top }
        val isSame = top != null && hasFolder && SafeName.of(top).equals(order.target.name, ignoreCase = true)
        return if (isSame) order.target.absoluteFile.parentFile ?: order.target else order.target
    }
}
