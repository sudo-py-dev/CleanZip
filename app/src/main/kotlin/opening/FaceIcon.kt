package com.cleanzip.app.opening

import android.graphics.Bitmap
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cleanzip.app.R
import com.cleanzip.app.files.Kind
import com.cleanzip.app.ui.KindIcon
import com.cleanzip.app.ui.theme.Corner
import com.cleanzip.app.ui.theme.KindColors
import com.cleanzip.app.ui.theme.Motion
import com.cleanzip.app.ui.theme.Size
import com.cleanzip.app.ui.theme.Space
import java.io.File

/** Null until it is found. It is looked for only while the line is on the screen. */
@Composable
internal fun faceOf(
    name: String,
    file: File?,
): Face? {
    val faces = LocalFaces.current ?: return null
    val version by faces.version.collectAsStateWithLifecycle()
    val face by produceState(faces.known(name, file), name, file, version) { value = faces.find(name, file) }
    return face
}

/** The picture of a file, or the icon of its app. Without a [face] it is the icon of its [kind]. */
@Composable
internal fun FaceIcon(
    kind: Kind,
    face: Face?,
) = Crossfade(face, animationSpec = Motion.calm(), label = "face") { now ->
    Box(Modifier.size(Size.badge), Alignment.Center) {
        when {
            now == null -> KindIcon(kind)
            now.isPreview -> Preview(now.picture, isMovie = kind == Kind.MOVIE)
            else -> AppIcon(now.picture)
        }
    }
}

@Composable
internal fun AppIcon(icon: Bitmap) = Image(remember(icon) { icon.asImageBitmap() }, null, Modifier.size(Size.app))

@Composable
private fun Preview(
    picture: Bitmap,
    isMovie: Boolean,
) = Box(Modifier.size(Size.badge).clip(RoundedCornerShape(Corner.preview)), Alignment.Center) {
    val shown = remember(picture) { picture.asImageBitmap() }
    Image(shown, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
    if (isMovie) {
        Box(Modifier.size(Size.play).background(KindColors.shade, CircleShape), Alignment.Center) {
            Icon(
                painterResource(R.drawable.ic_play),
                null,
                Modifier.padding(Space.hair).fillMaxSize(),
                KindColors.onShade,
            )
        }
    }
}
