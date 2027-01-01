package com.cleanfolder.app.engine

import java.io.File
import java.nio.file.Files

/** One trip of the [Mover] while it runs. */
internal class Haul(
    private val halves: Halves,
    private val isMove: Boolean,
    private val weight: Long,
    private val watcher: Watcher,
    gone: List<String> = emptyList(),
) {
    private val steps = ArrayList<Step>()
    private val left = ArrayList(gone)
    private val carbon = Carbon(isMove, weight, watcher)

    // why: they count while the files go
    private var bytes = 0L
    private var tops = 0
    private var forAll: Choice? = null

    fun arrived(made: List<File>) = Arrived(made, steps, carbon.files, bytes, left, watcher.isStopped)

    /** One of so many chosen things is through. When only places change, no byte tells how far it is. */
    fun done(count: Int) {
        tops++
        if (weight == 0L) watcher.onProgress(tops.toFloat() / count, carbon.files)
    }

    /** Its new place. Null when it stays, because of an answer, Stop, or a file that cannot be read. */
    fun carry(
        file: File,
        into: File,
        name: String = file.name,
    ): File? {
        if (watcher.isStopped) return null
        val place = into.resolve(name)
        // Two folders with one name become one
        if (file.isDirectory && place.isDirectory && !place.isLike(file)) return place.also { fill(file, it) }
        val target = freeOrChosen(file, place) ?: return null
        return when {
            isMove && file.isNear(into) && file.renameTo(target) -> target.also { count(file, it) }
            Files.isSymbolicLink(file.toPath()) -> null.also { left += file.name }
            file.isDirectory -> carryFolder(file, target)
            else -> copy(file, target)
        }
    }

    private fun carryFolder(
        folder: File,
        target: File,
    ): File {
        val new = make(target)
        val before = steps.size
        fill(folder, new)
        // All of it went, so it can go back as one
        if (isMove && !folder.exists()) {
            steps.subList(before, steps.size).clear()
            steps += Step(folder, new)
        }
        return new
    }

    /** What is in [from] goes into [to]. A folder that is empty then goes, too. */
    private fun fill(
        from: File,
        to: File,
    ) {
        val time = from.lastModified()
        val inside = from.listFiles()
        if (inside == null) left += from.name
        inside?.sortedBy { it.name }?.forEach { carry(it, to) }
        to.setLastModified(time)
        if (isMove && !watcher.isStopped) from.delete() // with something in it, it cannot be deleted this way
    }

    /** A card takes fewer signs in a name than a phone. */
    private fun make(folder: File): File {
        if (folder.mkdir()) return folder
        return safe(folder).takeIf { it.mkdir() } ?: throw Problem.CannotWrite()
    }

    private fun safe(file: File) = SafeName.free(file.resolveSibling(SafeName.of(file.name)))

    /** Null when the person wants to keep what is there. */
    private fun freeOrChosen(
        file: File,
        place: File,
    ): File? {
        if (!place.exists()) return place
        // A folder never gives way to a file, and a copy beside its original needs no question
        if (file.isDirectory || place.isDirectory || place.isLike(file)) return SafeName.free(place)
        val choice =
            forAll ?: watcher.sameName(place).let { answer ->
                if (answer.isForAll) forAll = answer.choice
                answer.choice
            }
        return when {
            watcher.isStopped || choice == Choice.SKIP -> null
            choice == Choice.REPLACE -> place
            else -> SafeName.free(place)
        }
    }

    private fun File.isLike(other: File) = canonicalPath == other.canonicalPath

    private fun count(
        from: File,
        to: File,
    ) {
        steps += Step(from, to)
        carbon.files += to.walk().count { it.isFile }
    }

    private fun copy(
        file: File,
        target: File,
    ): File? {
        val half = halves.begin(target.absoluteFile.parentFile ?: throw Problem.CannotWrite(), target.name)
        try {
            val size = file.length()
            val time = file.lastModified()
            val isWhole = carbon.write(file, half) && (!isMove || carbon.isSame(file, half))
            if (watcher.isStopped) return null
            if (!isWhole || file.length() != size || file.lastModified() != time || half.length() != size) {
                left += file.name // it cannot be read, or somebody writes it right now
                return null
            }
            half.setLastModified(time)
            val place = if (half.renameTo(target)) target else safe(target)
            if (place != target && !half.renameTo(place)) throw Problem.CannotWrite()
            bytes += size
            count(file, place)
            if (isMove && !file.delete()) left += file.name
            return place
        } finally {
            halves.end(half)
        }
    }
}
