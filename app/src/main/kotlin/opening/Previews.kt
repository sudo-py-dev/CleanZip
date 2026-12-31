package com.cleanzip.app.opening

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.media.MediaMetadataRetriever
import android.os.Build
import androidx.core.graphics.scale
import com.cleanzip.app.files.Kind
import java.io.File
import java.io.IOException

internal fun hasPreview(name: String) =
    when (Kind.of(name)) {
        Kind.PICTURE, Kind.MOVIE -> true
        Kind.APP -> endingOf(name) == "apk"
        else -> false
    }

/** Null when the file is broken, or of a kind that this phone cannot read. */
internal fun Context.previewOf(
    file: File,
    kind: Kind,
): Bitmap? =
    try {
        when (kind) {
            Kind.PICTURE -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) photo(file) else oldPhoto(file)
            Kind.MOVIE -> frame(file)
            else -> appIn(file)
        }
    } catch (_: IOException) {
        null
    } catch (_: RuntimeException) {
        // why: a strange file ends the readers of Android in many ways, and a list must stay a list
        null
    } catch (_: OutOfMemoryError) {
        null // why: a made-up picture can say that it is as big as a house
    }

@androidx.annotation.RequiresApi(Build.VERSION_CODES.P)
private fun photo(file: File): Bitmap =
    ImageDecoder.decodeBitmap(ImageDecoder.createSource(file)) { decoder, info, _ ->
        decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
        decoder.setTargetSampleSize(stepFor(info.size.width, info.size.height))
    }

private fun oldPhoto(file: File): Bitmap? {
    val look = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(file.path, look)
    val options = BitmapFactory.Options().apply { inSampleSize = stepFor(look.outWidth, look.outHeight) }
    return BitmapFactory.decodeFile(file.path, options)
}

/** Only each second, fourth or eighth dot is read, so a big photo takes neither long nor much memory. */
internal fun stepFor(
    width: Int,
    height: Int,
) = (minOf(width, height) / SIDE).takeHighestOneBit().coerceAtLeast(1)

private fun frame(file: File): Bitmap? {
    val reader = MediaMetadataRetriever()
    return try {
        reader.setDataSource(file.path)
        val frame = reader.frameAtTime ?: return null
        val step = stepFor(frame.width, frame.height)
        frame.scale(frame.width / step, frame.height / step)
    } finally {
        reader.release()
    }
}

/** The app that an APK file would install. */
private fun Context.appIn(file: File): Bitmap? {
    val app = packageManager.getPackageArchiveInfo(file.path, 0)?.applicationInfo ?: return null
    app.sourceDir = file.path
    app.publicSourceDir = file.path
    return app.loadIcon(packageManager).small()
}

private const val SIDE = 144
