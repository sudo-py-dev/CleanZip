package com.cleanfolder.app.hidden

import android.graphics.ImageDecoder
import java.io.File
import java.io.IOException

/**
 * When two threads open the first two photo files at the same moment, the pretended Android of the tests ends the whole
 * process with "Class not found: java/nio/FloatBuffer". A real phone does not. Once one was opened, all is well. It has
 * to be a file: a photo out of the memory goes another way.
 */
fun readOnePhotoFirst() {
    val file = File.createTempFile("first", ".jpg").apply { writeText("no photo") }
    try {
        ImageDecoder.decodeBitmap(ImageDecoder.createSource(file))
    } catch (_: IOException) {
        // why: it is no photo, and that it was opened is enough
    } finally {
        file.delete()
    }
}
