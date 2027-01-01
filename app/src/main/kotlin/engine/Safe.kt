package com.cleanfolder.app.engine

import java.io.DataInputStream
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

/**
 * The safe folder. Each file in it is closed by itself and knows its own name and place, so there is no list that can
 * get lost. A file is always whole in one of the two places: the old one goes only when the new one was read and compared.
 */
class Safe(
    private val storages: () -> List<File>,
    private val halves: Halves,
    private val rounds: Int? = null,
) {
    private val home get() = (storages().firstOrNull() ?: throw Problem.CannotWrite()).resolve(FOLDER)

    val lock get() = home.let { home -> rounds?.let { SafeLock(home, it) } ?: SafeLock(home) }

    val isMade get() = storages().isNotEmpty() && lock.isMade

    /** What was not finished when the phone turned off. */
    fun clean() {
        if (isMade) {
            home
                .listFiles()
                .orEmpty()
                .filter { it.name.endsWith(SafeLock.HALF) }
                .forEach { it.delete() }
        }
    }

    fun all(key: SafeKey): List<Kept> =
        home.listFiles().orEmpty().filter { it.name.endsWith(ENDING) }.mapNotNull { file ->
            val label = Sealed.labelOf(file, key) ?: return@mapNotNull null
            Kept(file, label.way, File(label.home), label.size, label.time, label.isFolder)
        }

    /** They leave their old place. A folder comes with all that is in it. */
    fun put(
        chosen: List<File>,
        key: SafeKey,
        watcher: Watcher,
    ): Passed {
        if (chosen.any { home.startsWith(it) }) throw Problem.IntoItself()
        val things = chosen.flatMap(::goersIn)
        check(things.map { it.file }, home)
        val taken = all(key).mapTo(HashSet()) { it.way }
        // A folder keeps its files together, also when one with its name is in here already
        val tops =
            chosen.associateWith { top ->
                freeWay(top.name) { way ->
                    taken.any {
                        it == way ||
                            it.startsWith("$way/")
                    }
                }
            }
        val pass = Pass(key, watcher, things.sumOf { it.file.length() } * 2)
        for (thing in things) {
            val way = tops.getValue(thing.top) + thing.below
            if (pass.step(thing.file.name) { putOne(thing.file, way, pass) }) taken += way
            if (watcher.isStopped) break
        }
        if (!watcher.isStopped) chosen.forEach(::prune)
        return pass.end(emptyList())
    }

    private fun putOne(
        file: File,
        way: String,
        pass: Pass,
    ): File? {
        val isFolder = file.isDirectory
        val stamp = Stamp(file)
        val size = if (isFolder) 0 else stamp.length
        val place = home.resolve("${UUID.randomUUID()}$ENDING")
        val half = place.resolveSibling("${place.name}${SafeLock.HALF}")
        try {
            val isWritten =
                FileOutputStream(half).use { out ->
                    val salt =
                        Sealed.writeLabel(
                            Label(way, file.absolutePath, size, stamp.time, isFolder),
                            pass.key,
                            out,
                        )
                    val isWhole =
                        isFolder || file.inputStream().use { Sealed.write(it, out, pass.key, salt, pass::read) }
                    out.fd.sync() // or it is only in the memory when the old one goes
                    isWhole
                }
            val isSame = isWritten && (isFolder || isSame(file, half, pass))
            if (!isSame || Stamp(file) != stamp || !half.renameTo(place)) return null
            // It cannot leave its place, so it is not in two
            if (!file.delete()) return null.also { place.delete() }
            return place
        } finally {
            half.delete()
        }
    }

    private fun isSame(
        file: File,
        half: File,
        pass: Pass,
    ) = DataInputStream(file.inputStream()).use { input ->
        val isRead =
            Sealed.read(half, pass.key) { block ->
                block.contentEquals(ByteArray(block.size).also(input::readFully)) && pass.read(block.size)
            }
        isRead && input.read() < 0
    }

    /** Back to where they were. Where that is gone, into Download. */
    fun takeOut(
        chosen: List<Kept>,
        key: SafeKey,
        watcher: Watcher,
    ): Passed {
        val pass = Pass(key, watcher, chosen.sumOf { it.size })
        for (kept in chosen) {
            pass.step(kept.name) {
                val folder = homeOf(kept)
                check(listOf(kept.file), folder)
                val name = SafeName.of(kept.name)
                val out =
                    if (kept.isFolder) {
                        folder.resolve(name).takeIf { it.isDirectory || it.mkdirs() }
                    } else {
                        writeOut(kept, folder, name, pass)
                    }
                out?.also { kept.file.delete() }
            }
            if (watcher.isStopped) break
        }
        return pass.end(pass.made)
    }

    private fun writeOut(
        kept: Kept,
        folder: File,
        name: String,
        pass: Pass,
    ): File? {
        val half = halves.begin(folder, name)
        try {
            if (!open(kept, pass.key, half, pass::read)) return null
            half.setLastModified(kept.time)
            return SafeName.free(folder.resolve(name)).takeIf(half::renameTo)
        } finally {
            halves.end(half)
        }
    }

    /** Writes what is in it to [place], which nobody else may read. False when [onRead] said stop. */
    fun open(
        kept: Kept,
        key: SafeKey,
        place: File,
        onRead: (Int) -> Boolean,
    ): Boolean =
        FileOutputStream(place).use { out ->
            val isWhole =
                Sealed.read(kept.file, key) {
                    out.write(it)
                    onRead(it.size)
                }
            out.fd.sync()
            isWhole
        }

    private fun homeOf(kept: Kept): File {
        val storages = storages()
        val storage = storages.firstOrNull { kept.home.startsWith(it) }
        val old = storage?.let { SafeName.placeIn(it, kept.home.relativeTo(it).path) }?.parentFile
        if (old != null && (old.isDirectory || old.mkdirs()) && old.canWrite()) return old
        val download = (storages.firstOrNull() ?: throw Problem.CannotWrite()).resolve("Download")
        val folder = SafeName.placeIn(download, kept.way)?.parentFile ?: download
        return folder.takeIf { it.isDirectory || it.mkdirs() } ?: throw Problem.CannotWrite()
    }

    /** One after the other leaves its old place, so there is room for the next. On another storage all need it at once. */
    private fun check(
        files: List<File>,
        into: File,
    ) {
        val sizes = files.filter { it.isFile }.map { it.length() }
        val weight = if (files.all { it.isNear(into) }) sizes.maxOrNull() ?: 0 else sizes.sum()
        val missing = weight + Limit.reserveFor(weight) - into.usableSpace
        if (missing > 0) throw Problem.NoSpace(missing)
    }

    companion object {
        const val FOLDER = ".CleanFolderSafe"
        private const val ENDING = ".safe"
    }
}
