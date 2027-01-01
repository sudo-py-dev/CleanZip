package com.cleanfolder.app.engine

import net.sf.sevenzipjbinding.ExtractOperationResult
import net.sf.sevenzipjbinding.SevenZip
import net.sf.sevenzipjbinding.SevenZipException
import java.io.DataInputStream
import java.io.File
import java.io.IOException

/** Takes the original files away, when they are in the new archive for sure. */
internal class Originals(
    private val archives: Archives,
) {
    /**
     * Only after the new archive was read again and every file in it is like its original. False: it was stopped.
     * With [tar], what was packed has to be exactly this TAR, and the files are compared in there.
     */
    fun delete(
        recipe: Recipe,
        things: List<Thing>,
        made: List<File>,
        tar: File?,
        progress: Progress,
    ): Boolean {
        val isWhole =
            try {
                if (tar == null) {
                    isLike(made.first(), things, recipe.password, progress)
                } else {
                    isPacked(made.first(), tar, Stretch(progress, 0f, HALF, things.size)) &&
                        isLike(tar, things, null, Stretch(progress, HALF, 1f))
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

    private fun isLike(
        archive: File,
        things: List<Thing>,
        password: String?,
        progress: Progress,
    ): Boolean {
        val contents = archives.open(archive, password)
        return Comparing(contents, things, password, progress).use {
            archives.extract(contents, password, contents.files, it)
            it.isWhole
        }
    }

    /** Nothing is unpacked onto the phone for this. */
    private fun isPacked(
        packed: File,
        tar: File,
        progress: Progress,
    ): Boolean {
        val all = tar.length().coerceAtLeast(1)
        var done = 0L // why: it comes in pieces
        return try {
            DataInputStream(tar.inputStream().buffered()).use { original ->
                val parts = Parts(packed, null)
                val result =
                    parts.use {
                        SevenZip.openInArchive(null, it.start(), it).use { archive ->
                            archive.extractSlow(0) { data ->
                                if (progress.isStopped || !original.hasNext(data)) throw Enough()
                                done += data.size
                                progress.onProgress(done.toFloat() / all, 0)
                                data.size
                            }
                        }
                    }
                result == ExtractOperationResult.OK && original.read() < 0
            }
        } catch (_: SevenZipException) {
            false
        } catch (_: IOException) {
            false
        }
    }

    private companion object {
        const val HALF = 0.5f
    }
}

/** One stretch of a longer way. */
internal class Stretch(
    private val whole: Progress,
    private val from: Float,
    private val to: Float,
    /** Where the engine sees one file, but all these are in it. */
    private val all: Int? = null,
) : Progress {
    override val isStopped get() = whole.isStopped

    override fun onProgress(
        part: Float,
        reached: Int,
    ) = whole.onProgress(from + (to - from) * part, all ?: reached)
}
