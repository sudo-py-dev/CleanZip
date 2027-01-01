package com.cleanfolder.app.engine

import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.io.InputStream

/** An archive that another app lends. [size] is what that app says, and it can be wrong or missing. */
class Lent(
    val name: String,
    val size: Long?,
    val open: () -> InputStream,
)

/** The engine jumps back and forth in an archive, so one that is only lent is copied first. Each is in its own folder. */
class Borrowed(
    private val home: File,
) {
    /** What an earlier start of the app left goes before the first new one comes. */
    private val isClean by lazy { home.deleteRecursively() }

    fun clean() = isClean

    fun isIn(folder: File?) = folder?.parentFile == home

    /** Throws a [Problem]. Null when it was stopped. No half copy stays. */
    fun take(
        lent: Lent,
        isStopped: () -> Boolean,
        onPart: (Float) -> Unit,
    ): File? {
        val folder = room()
        val limit = Limit(Long.MAX_VALUE, folder)
        val copy = folder.resolve(SafeName.of(lent.name))
        val isWhole =
            try {
                limit.problemWith(sane(lent.size ?: 0))?.let { throw it }
                input(lent).use { from ->
                    FileOutputStream(copy).use { copy(lent, from, it, copy, limit, isStopped, onPart) }
                }
            } catch (problem: Problem) {
                folder.deleteRecursively()
                throw problem
            } catch (_: IOException) {
                folder.deleteRecursively()
                throw Problem.CannotRead(lent.name)
            }
        if (!isWhole) folder.deleteRecursively()
        return copy.takeIf { isWhole }
    }

    /** A folder for one archive. */
    private fun room(): File {
        clean()
        return generateSequence(1) { it + 1 }.map { home.resolve("$it") }.first { it.mkdirs() }
    }

    /** [archive] came out of another one, and lies in a private place already. */
    fun keep(archive: File): File = room().resolve(archive.name).also(archive::renameTo)

    private fun input(lent: Lent): InputStream =
        try {
            lent.open()
        } catch (_: RuntimeException) {
            // why: the other app answers here. It can take the access back, or be broken in its own way
            throw Problem.CannotRead(lent.name)
        }

    /** False when it was stopped. */
    private fun copy(
        lent: Lent,
        from: InputStream,
        to: FileOutputStream,
        copy: File,
        limit: Limit,
        isStopped: () -> Boolean,
        onPart: (Float) -> Unit,
    ): Boolean {
        val size = lent.size?.takeIf { it > 0 }
        val some = ByteArray(STEP)
        generateSequence { from.read(some).takeIf { it >= 0 } }.forEach { count ->
            if (isStopped()) return false
            val before = to.channel.position()
            try {
                to.write(some, 0, count)
            } catch (_: IOException) {
                throw writeProblem(copy, size?.minus(before) ?: count.toLong(), before)
            }
            // The other app can send without an end
            limit.after(count)?.let { throw it }
            if (size != null) onPart(((before + count).toFloat() / size).coerceAtMost(1f))
        }
        return true
    }

    /** Nobody needs it any more. Any other archive stays where it is. The desk and a job can both say so. */
    @Synchronized
    fun forget(archive: File) {
        val folder = archive.parentFile ?: return
        if (isIn(folder)) folder.deleteRecursively()
    }

    private companion object {
        const val STEP = 128 * 1024
    }
}
