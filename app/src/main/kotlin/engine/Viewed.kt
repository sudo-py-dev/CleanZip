package com.cleanfolder.app.engine

import java.io.File
import java.util.UUID

/**
 * Takes one file out of an archive, only to look at it. It lies in a private place, and other apps read it from there.
 * [now] is the time in milliseconds.
 */
class Viewed(
    private val home: File,
    private val archives: Archives,
    halves: Halves,
    private val now: () -> Long = System::currentTimeMillis,
) {
    private val extractor = Extractor(archives, halves)

    /** Not at each start, because Android can end this app while another one still reads. After a day nobody does. */
    @Synchronized
    fun clean() =
        home
            .listFiles()
            .orEmpty()
            .filter { now() - it.lastModified() > DAY }
            .forEach { it.deleteRecursively() }

    fun isIn(file: File) = file.parentFile?.parentFile == home

    /** A place for a file with this name that is on its way into an archive. It is empty, and nobody else has it. */
    fun placeFor(name: String): File {
        val folder = home.resolve("new-${UUID.randomUUID()}")
        folder.mkdirs()
        return folder.resolve(name)
    }

    /** For a file out of the safe folder. It is gone as soon as that is closed. */
    fun placeForSecret(name: String): File {
        val folder = home.resolve("$SECRET${UUID.randomUUID()}")
        folder.mkdirs()
        return folder.resolve(SafeName.of(name))
    }

    fun isSecret(file: File) = isIn(file) && file.parentFile?.name?.startsWith(SECRET) == true

    fun forgetSecrets() =
        home
            .listFiles()
            .orEmpty()
            .filter { it.name.startsWith(SECRET) }
            .forEach { it.deleteRecursively() }

    /** Throws a [Problem]. Null when it was stopped. */
    fun take(
        contents: Contents,
        entry: Entry,
        password: String?,
        progress: Progress,
    ): File? {
        clean()
        val file = contents.file
        val folder = home.resolve("${file.path.hashCode()}-${file.length()}-${file.lastModified()}-${entry.index}")
        folder.taken()?.let { return it.also { folder.setLastModified(now()) } }
        folder.mkdirs()
        val order = Order(contents, listOf(entry), folder, password, Manner(Choice.REPLACE, isFlat = true))
        val outcome =
            try {
                extractor.extract(order, Alone(progress))
            } catch (problem: Problem) {
                folder.deleteRecursively()
                throw problem
            }
        val taken = folder.taken()
        if (taken == null) folder.deleteRecursively()
        if (taken == null && !outcome.isStopped) throw Problem.CannotRead(entry.way.substringAfterLast('/'))
        return taken
    }

    private fun File.taken() = listFiles().orEmpty().singleOrNull { !Halves.isHalf(it.name) }

    /** Nothing else is in its folder, so there is nothing to ask. */
    private class Alone(
        progress: Progress,
    ) : Watcher,
        Progress by progress {
        override fun sameName(file: File) = Answer(Choice.REPLACE, isForAll = true)
    }

    private companion object {
        const val SECRET = "secret-"
        const val DAY = 24 * 60 * 60 * 1_000L
    }
}
