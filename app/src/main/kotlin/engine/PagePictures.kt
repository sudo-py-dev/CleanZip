package com.cleanfolder.app.engine

import android.graphics.Bitmap
import java.io.File
import java.io.FileOutputStream
import java.io.IOException

/** Writes one page as a picture, and never leaves half of it. */
class PagePictures(
    private val halves: Halves,
) {
    /** Gives its place, which has a number when the name is taken. Throws a [Problem]. */
    fun write(
        picture: Bitmap,
        file: File,
    ): File {
        val folder = file.absoluteFile.parentFile ?: throw Problem.CannotWrite()
        val place = SafeName.free(file)
        val half = halves.begin(folder, place.name)
        try {
            val isWhole =
                FileOutputStream(half).use { out ->
                    picture.compress(Bitmap.CompressFormat.PNG, BEST, out).also { out.fd.sync() }
                }
            if (!isWhole || !half.renameTo(place)) throw Problem.CannotWrite()
        } catch (_: IOException) {
            throw writeProblem(half, picture.allocationByteCount.toLong(), half.length())
        } finally {
            halves.end(half)
        }
        return place
    }

    private companion object {
        const val BEST = 100
    }
}
