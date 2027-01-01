package com.cleanfolder.app.view

import android.graphics.Bitmap
import android.graphics.drawable.Animatable
import android.graphics.drawable.Drawable
import android.widget.ImageView
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.viewinterop.AndroidView
import com.cleanfolder.app.R
import com.cleanfolder.app.files.Item
import com.cleanfolder.app.files.Kind
import com.cleanfolder.app.opening.Detail
import com.cleanfolder.app.opening.faceOf
import com.cleanfolder.app.opening.movingOf
import com.cleanfolder.app.opening.previewOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** What was read of a file. Without a picture this phone cannot show it. */
private class Read(
    val picture: Bitmap?,
    val moving: Drawable? = null,
)

/** The small picture of the list is there at once, and the sharp one takes its place. */
@Composable
internal fun pictureOf(
    item: Item,
    detail: Detail,
): Bitmap? = readOf(item, detail)?.picture

@Composable
private fun readOf(
    item: Item,
    detail: Detail,
): Read? {
    val context = LocalContext.current
    val small = faceOf(item.file.name, item.file)?.takeIf { it.isPreview }?.picture
    val sharp by produceState<Read?>(null, item.file, detail) {
        val read =
            withContext(Dispatchers.IO) {
                val moving = if (item.kind == Kind.PICTURE) movingOf(item.file) else null
                if (moving != null) Read(null, moving) else Read(context.previewOf(item.file, item.kind, detail))
            }
        // Too big to be read closely: the one before is good enough
        if (read.picture != null || read.moving != null || value == null) value = read
    }
    return sharp?.takeIf { it.picture != null || it.moving != null } ?: small?.let { Read(it) } ?: sharp
}

@Composable
internal fun BigPhoto(
    item: Item,
    isCurrent: Boolean,
    onTouch: () -> Unit,
    onOpenWith: (() -> Unit)?,
) {
    val zoom = remember(item.file) { Zoom() }
    LaunchedEffect(isCurrent) { if (!isCurrent) zoom.rest() }
    val read = readOf(item, if (zoom.isClose) Detail.CLOSE else Detail.SCREEN) ?: return
    val picture = read.picture
    val moving = read.moving
    val shape =
        when {
            picture != null -> picture.width.toFloat() / picture.height
            moving != null -> moving.intrinsicWidth.toFloat() / moving.intrinsicHeight
            else -> return CannotShow(R.string.no_photo, item.kind, onTouch, onOpenWith)
        }
    val name = stringResource(R.string.photo_named, item.file.name)
    Box(Modifier.fillMaxSize().zooms(zoom, { shape }, onTouch)) {
        if (picture != null) {
            val shown = remember(picture) { picture.asImageBitmap() }
            Image(shown, name, Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
        }
        if (moving != null) Moving(moving, name)
    }
}

/** A picture such as a GIF. */
@Composable
private fun Moving(
    drawable: Drawable,
    name: String,
) = AndroidView(
    { context ->
        ImageView(context).apply {
            scaleType = ImageView.ScaleType.FIT_CENTER
            contentDescription = name
        }
    },
    Modifier.fillMaxSize(),
) { view ->
    if (view.drawable != drawable) view.setImageDrawable(drawable)
    (drawable as? Animatable)?.start()
}
