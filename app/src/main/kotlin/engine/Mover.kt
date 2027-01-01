package com.cleanfolder.app.engine

import java.io.File
import java.io.IOException
import java.io.RandomAccessFile
import java.nio.file.Files

/** Takes [files] into the folder [into]. */
class Trip(
    val files: List<File>,
    val into: File,
    /** They leave their old place. Otherwise they are there twice. */
    val isMove: Boolean,
)

/** A file or a whole folder that went from one place to the other. */
class Step(
    val from: File,
    val to: File,
)

/** How it ended. */
class Arrived(
    /** Each thing that was chosen, at its new place. */
    val made: List<File>,
    /** All that went, for the way back. */
    val steps: List<Step>,
    val files: Int,
    val bytes: Long,
    /** Names of what could not be read, or is still at its old place too. */
    val left: List<String>,
    val isStopped: Boolean,
)

/**
 * Copies and moves files of the phone. On one storage a thing only gets another place, whole or not at all. To another
 * one it is copied and compared first, and only then the old one goes. So each file is always whole in one of the two.
 */
class Mover(
    private val halves: Halves,
) {
    fun go(
        trip: Trip,
        watcher: Watcher,
    ): Arrived {
        val files = trip.files.filter { !trip.isMove || it.parentFile != trip.into }
        if (files.isEmpty()) throw Problem.SamePlace()
        if (files.any { trip.into.isIn(it) }) throw Problem.IntoItself()
        if (!trip.into.canWrite()) throw Problem.CannotWrite()
        // On the same storage nothing is written, so it needs no space
        val copied = if (trip.isMove) files.filterNot { it.isNear(trip.into) } else files
        val weight = weigh(copied, watcher)
        check(copied, trip.into, weight)
        return Haul(halves, trip.isMove, weight, watcher).run {
            val made = files.mapNotNull { file -> carry(file, trip.into).also { done(files.size) } }
            arrived(made)
        }
    }

    /** What is gone by now stays away, and nothing is written over what took the old place. */
    fun back(
        steps: List<Step>,
        watcher: Watcher,
    ): Arrived {
        val ways = steps.asReversed().filter { it.to.exists() && !it.from.exists() }
        val gone = steps.filterNot { it in ways }.map { it.from.name }
        val far = ways.filterNot { step -> step.from.nearest()?.let { step.to.isNear(it) } ?: false }.map { it.to }
        val weight = weigh(far, watcher)
        steps.firstNotNullOfOrNull { it.from.nearest() }?.let { check(far, it, weight) }
        return Haul(halves, true, weight, watcher, gone).run {
            val made =
                ways.mapNotNull { step ->
                    val home = step.from.absoluteFile.parentFile
                    if (home == null || !(home.isDirectory || home.mkdirs())) throw Problem.CannotWrite()
                    carry(step.to, home, step.from.name).also { done(ways.size) }
                }
            arrived(made)
        }
    }

    private fun check(
        files: List<File>,
        into: File,
        weight: Long,
    ) {
        if (files.isEmpty()) return
        val missing = weight + Limit.reserveFor(weight) - into.usableSpace
        if (missing > 0) throw Problem.NoSpace(missing)
        val biggest = files.maxOf { top -> top.walk().filter { it.isFile }.maxOfOrNull { it.length() } ?: 0 }
        if (biggest >= MOST_ON_OLD_CARD && !takes(biggest, into)) throw Problem.TooBig()
    }

    /** An old card refuses the length at once, before one byte is copied. */
    private fun takes(
        size: Long,
        into: File,
    ): Boolean {
        val half = halves.begin(into, into.name)
        return try {
            RandomAccessFile(half, "rw").use { it.setLength(size) }
            true
        } catch (_: IOException) {
            false
        } finally {
            halves.end(half)
        }
    }

    private fun weigh(
        files: List<File>,
        progress: Progress,
    ) = files.sumOf { top ->
        top
            .walk()
            .takeWhile { !progress.isStopped }
            .filter { it.isFile }
            .sumOf { it.length() }
    }
}

/** On the same storage, so it can go there without being copied. When the phone does not say, renaming finds it out. */
internal fun File.isNear(other: File): Boolean {
    val one = device() ?: return true
    val two = other.device() ?: return true
    return one == two
}

private fun File.device() =
    try {
        Files.getAttribute(toPath(), "unix:dev")
    } catch (_: IOException) {
        null
    } catch (_: UnsupportedOperationException) {
        null
    } catch (_: IllegalArgumentException) {
        null
    }

private fun File.isIn(folder: File) = folder.isDirectory && "$canonicalPath/".startsWith("${folder.canonicalPath}/")

/** The first folder above that is there. */
private fun File.nearest() = generateSequence(absoluteFile.parentFile) { it.parentFile }.firstOrNull { it.isDirectory }
