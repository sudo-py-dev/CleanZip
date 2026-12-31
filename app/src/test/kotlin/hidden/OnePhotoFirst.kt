package com.cleanzip.app.hidden

import android.graphics.ImageDecoder
import java.io.IOException
import java.nio.ByteBuffer

/**
 * When two threads read the first two photos at the same moment, the pretended Android of the tests ends the whole
 * process with "Class not found: java/nio/FloatBuffer". A real phone does not. Once one was read, all is well.
 */
fun readOnePhotoFirst() {
    try {
        ImageDecoder.decodeBitmap(ImageDecoder.createSource(ByteBuffer.wrap(ByteArray(1))))
    } catch (_: IOException) {
        // why: it is no photo, and that it was read is enough
    }
}
