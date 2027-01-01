// why: it reads one number, and only on Android 8. A library for that would make the app bigger
@file:SuppressLint("ExifInterface")

package com.cleanfolder.app.opening

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.graphics.drawable.Animatable
import android.graphics.drawable.Drawable
import android.media.ExifInterface
import android.media.MediaMetadataRetriever
import android.os.Build
import androidx.core.graphics.scale
import com.cleanfolder.app.files.Kind
import com.cleanfolder.app.files.MOST_DOTS
import com.cleanfolder.app.files.stepFor
import java.io.File
import java.io.IOException

internal fun hasPreview(name: String) =
    when (Kind.of(name)) {
        Kind.PICTURE, Kind.MOVIE -> true
        Kind.APP -> endingOf(name) == "apk"
        else -> false
    }

/** How much of a picture is read. [side] is the shorter one, and [dots] is the most of all. */
enum class Detail(
    val side: Int,
    val dots: Long,
) {
    SMALL(144, MOST_DOTS),
    TILE(360, MOST_DOTS),
    SCREEN(1_440, MOST_DOTS),

    /** For who looks at it closely. */
    CLOSE(10_000, 16_000_000),
}

/** Null when the file is broken, or of a kind that this phone cannot read. */
internal fun Context.previewOf(
    file: File,
    kind: Kind,
    detail: Detail = Detail.SMALL,
): Bitmap? =
    try {
        when (kind) {
            Kind.PICTURE ->
                if (Build.VERSION.SDK_INT >=
                    Build.VERSION_CODES.P
                ) {
                    photo(file, detail)
                } else {
                    oldPhoto(file, detail)
                }
            Kind.MOVIE -> frame(file, detail)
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
private fun photo(
    file: File,
    detail: Detail,
): Bitmap =
    ImageDecoder.decodeBitmap(ImageDecoder.createSource(file)) { decoder, info, _ ->
        decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
        decoder.setTargetSampleSize(stepFor(info.size.width, info.size.height, detail.side, detail.dots))
    }

private fun oldPhoto(
    file: File,
    detail: Detail,
): Bitmap? {
    val look = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(file.path, look)
    val options =
        BitmapFactory.Options().apply {
            inSampleSize =
                stepFor(look.outWidth, look.outHeight, detail.side, detail.dots)
        }
    val photo = BitmapFactory.decodeFile(file.path, options) ?: return null
    val turn = ExifInterface(file.path).turn
    if (turn == 0f) return photo
    return Bitmap.createBitmap(photo, 0, 0, photo.width, photo.height, Matrix().apply { postRotate(turn) }, true)
}

/** The phone was held on its side. Newer Androids turn the photo themselves. */
private val ExifInterface.turn get() =
    when (getAttributeInt(ExifInterface.TAG_ORIENTATION, 0)) {
        ExifInterface.ORIENTATION_ROTATE_90 -> 90f
        ExifInterface.ORIENTATION_ROTATE_180 -> 180f
        ExifInterface.ORIENTATION_ROTATE_270 -> 270f
        else -> 0f
    }

/** Null when nothing in it moves. */
internal fun movingOf(file: File): Drawable? {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P || endingOf(file.name) !in setOf("gif", "webp")) return null
    return try {
        val drawable =
            ImageDecoder.decodeDrawable(ImageDecoder.createSource(file)) { decoder, info, _ ->
                decoder.setTargetSampleSize(
                    stepFor(info.size.width, info.size.height, Detail.SCREEN.side, Detail.SCREEN.dots),
                )
            }
        drawable.takeIf { it is Animatable }
    } catch (_: IOException) {
        null
    }
}

private fun frame(
    file: File,
    detail: Detail,
): Bitmap? {
    val reader = MediaMetadataRetriever()
    return try {
        reader.setDataSource(file.path)
        val frame = reader.frameAtTime ?: return null
        val step = stepFor(frame.width, frame.height, detail.side, detail.dots)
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
