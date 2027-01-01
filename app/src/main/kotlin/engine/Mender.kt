package com.cleanfolder.app.engine

import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.IOException

/** [file] is the new archive, with [files] in it. So many as [lost] began, but were not whole. */
class Mended(
    val file: File,
    val files: Int,
    val lost: Int,
)

/** Makes a new ZIP out of all that is still whole in a broken one. The broken one stays as it is. */
class Mender(
    private val halves: Halves,
) {
    /** Throws a [Problem]. Null when it was stopped. */
    fun mend(
        broken: File,
        target: File,
        progress: Progress,
    ): Mended? {
        val folder = target.absoluteFile.parentFile ?: throw Problem.CannotWrite()
        val missing = broken.length() - folder.usableSpace
        if (missing > 0) throw Problem.NoSpace(missing)
        val half = halves.begin(folder, target.name)
        try {
            val (files, lost) =
                try {
                    ZipReader(broken, progress).use { from -> write(from, half, progress) }
                } catch (e: IOException) {
                    if (progress.isStopped) return null
                    throw if (e is WriteError) {
                        writeProblem(
                            half,
                            broken.length(),
                            half.length(),
                        )
                    } else {
                        Problem.Unreadable()
                    }
                }
            if (progress.isStopped) return null
            if (files == 0) throw Problem.Unreadable()
            val name = SafeName.free(target)
            if (!half.renameTo(name)) throw Problem.CannotWrite()
            return Mended(name, files, lost)
        } finally {
            halves.end(half)
        }
    }

    private class WriteError(
        cause: IOException,
    ) : IOException(cause)

    private fun write(
        from: ZipReader,
        half: File,
        progress: Progress,
    ): Pair<Int, Int> {
        val scan = ZipScan(from, progress)
        val out =
            try {
                FileOutputStream(half)
            } catch (_: IOException) {
                throw Problem.CannotWrite()
            }
        return out.use {
            val list = ByteArrayOutputStream()
            var at = 0L // why: each file begins where the last one ended
            var files = 0
            val put = { some: ByteArray, count: Int ->
                try {
                    out.write(some, 0, count)
                } catch (e: IOException) {
                    throw WriteError(e)
                }
            }
            scan.pieces().forEach { piece ->
                from.each(piece.start, piece.end, put)
                list.write(ZipList.line(piece, at))
                at += piece.end - piece.start
                files++
            }
            val end = ZipList.end(files.toLong(), list.size().toLong(), at)
            put(list.toByteArray(), list.size())
            put(end, end.size)
            out.fd.sync()
            files to scan.lost
        }
    }
}
