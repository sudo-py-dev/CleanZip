package com.cleanfolder.app.engine

import net.sf.sevenzipjbinding.IInArchive
import net.sf.sevenzipjbinding.SevenZipException
import java.io.File
import java.io.IOException

/** What to do with an archive. [without] are the numbers of its files, [more] goes into its folder [into]. */
class Change(
    val without: Set<Int> = emptySet(),
    val more: List<File> = emptyList(),
    val into: String = "",
)

/** Adds files to an archive and deletes some, without unpacking what stays. */
class Changer(
    private val archives: Archives,
    private val halves: Halves,
    private val cores: Int = Runtime.getRuntime().availableProcessors(),
) {
    /**
     * Writes a new archive beside the old one, reads all of it, and only then puts it in the place of the old one.
     * Throws a [Problem]. Null when it was stopped. The old archive is untouched in both cases.
     */
    fun change(
        contents: Contents,
        password: String?,
        change: Change,
        progress: Progress,
    ): Made? {
        val format = contents.format ?: throw Problem.CannotWrite()
        if (contents.isLocked && password == null) throw Problem.NeedsPassword()
        val file = contents.file.absoluteFile
        val folder = file.parentFile ?: throw Problem.CannotWrite()
        val new = Thing.all(change.more, change.into)
        val kept = contents.after(change, new)
        val missing = file.length() + new.sumOf { it.size } - folder.usableSpace
        if (missing > 0) throw Problem.NoSpace(missing)
        // With a wrong password the old files would stay under theirs, and the new ones would get another
        val probe = contents.files.filter { it.isLocked && it.size != 0L }.minByOrNull { it.size ?: Long.MAX_VALUE }
        Tester(archives).test(contents, password, Stretch(progress, 0f, 0f), listOfNotNull(probe)) ?: return null
        val half = halves.begin(folder, file.name)
        try {
            val order = Rewrite(half, format, kept, new, password, hidesNames(contents))
            archives.with(contents, password) { write(it, order, Stretch(progress, 0f, WRITING)) }
            if (progress.isStopped) return null
            if (!isRight(order, Stretch(progress, WRITING, 1f))) {
                if (progress.isStopped) return null
                throw Problem.NotMade()
            }
            if (contents.isOld()) throw Problem.Changed()
            if (!half.renameTo(file)) throw Problem.CannotWrite()
            return Made(listOf(file), kept.count { !it.isFolder } + new.count { !it.isFolder }, contents.weight)
        } finally {
            halves.end(half)
        }
    }

    private class Rewrite(
        val half: File,
        val format: Format,
        val kept: List<Entry>,
        val new: List<Thing>,
        val password: String?,
        val hidesNames: Boolean,
    )

    /** What stays. A folder goes with the last file in it, and an old file when a new one has its way. */
    private fun Contents.after(
        change: Change,
        new: List<Thing>,
    ): List<Entry> {
        val ways = new.map { it.path }.toSet()
        val (gone, stay) = files.partition { it.index in change.without }
        val emptied = gone.flatMap { it.way.above() }.toSet() - stay.flatMap { it.way.above() }.toSet()
        return entries.filter { it.index !in change.without && it.way !in ways && !(it.isFolder && it.way in emptied) }
    }

    /** Then the names have to be hidden in the new one too. */
    private fun hidesNames(contents: Contents) =
        try {
            archives.open(contents.file)
            false
        } catch (_: Problem.NeedsPassword) {
            true
        }

    private fun write(
        archive: IInArchive,
        order: Rewrite,
        progress: Progress,
    ) {
        val old = order.kept.map { it.index }
        val feeder =
            if (order.password == null) {
                Feeder(order.new, progress, old)
            } else {
                LockingFeeder(order.new, progress, order.password, old)
            }
        val size = order.kept.sumOf { it.size ?: 0 } + order.new.sumOf { it.size }
        val out = PartsOut(order.half, null) { at -> feeder.stopFor(writeProblem(order.half, size, at)) }
        try {
            feeder.use {
                out.use {
                    val changed = archive.connectedOutArchive
                    changed.set(order.format.engine, Level.NORMAL, order.password != null, order.hidesNames, cores)
                    changed.updateItems(out, old.size + order.new.size, feeder)
                }
            }
        } catch (_: SevenZipException) {
            if (!progress.isStopped) throw feeder.problem ?: Problem.NotMade()
        } catch (_: IOException) {
            throw writeProblem(order.half, size, 0)
        }
    }

    /** It has exactly the files that it should have, and each of them can be read to its end. */
    private fun isRight(
        order: Rewrite,
        progress: Progress,
    ): Boolean =
        try {
            val made = archives.open(order.half, order.password)
            val wanted =
                order.kept.filter { !it.isFolder }.map { it.storedWay to it.size } +
                    order.new.filter { !it.isFolder }.map { it.path to it.size }
            val hasAll = made.files.map { it.storedWay to it.size }.sortedBy(::keyOf) == wanted.sortedBy(::keyOf)
            hasAll && Tester(archives).test(made, order.password, progress)?.broken?.isEmpty() == true
        } catch (_: Problem) {
            false
        }

    private fun keyOf(file: Pair<String, Long?>) = "${file.first} ${file.second}"

    /** Trip/Day 1/a.jpg is in Trip/Day 1 and in Trip. */
    private fun String.above() =
        generateSequence(this) {
            it.substringBeforeLast('/', "")
        }.drop(1).takeWhile { it.isNotEmpty() }

    private companion object {
        const val WRITING = 0.7f
    }
}
