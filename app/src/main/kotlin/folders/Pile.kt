package com.cleanzip.app.folders

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInRoot
import com.cleanzip.app.files.Kind
import com.cleanzip.app.live.LocalLive
import com.cleanzip.app.opening.FaceIcon
import com.cleanzip.app.opening.faceOf
import com.cleanzip.app.ui.theme.Motion
import com.cleanzip.app.ui.theme.Space
import java.io.File

/** The first files, one on the other like photos on a table. They come flying out of their lines. */
@Composable
internal fun Pile(files: List<File>) =
    Box(Modifier.padding(end = Space.s, bottom = Space.xs)) {
        files.take(MOST).asReversed().forEachIndexed { n, file ->
            val back = files.size.coerceAtMost(MOST) - 1 - n
            Box(Modifier.offset(Space.s * back, Space.xs * back).comesFrom(file.path)) {
                val kind = if (file.isDirectory) Kind.FOLDER else Kind.of(file.name)
                FaceIcon(kind, if (kind == Kind.FOLDER || kind == Kind.ARCHIVE) null else faceOf(file.name, file))
            }
        }
    }

@Composable
private fun Modifier.comesFrom(path: String): Modifier {
    val start = LocalLive.current?.starts?.get(path) ?: return this
    val part = remember(path, start) { Animatable(0f) }
    val here = remember { Place() }
    LaunchedEffect(start) { part.animateTo(1f, Motion.soft()) }
    return onPlaced { here.where = it }.graphicsLayer {
        val own = here.where?.takeIf { it.isAttached }?.positionInRoot() ?: Offset.Zero
        translationX = (start.x - own.x) * (1 - part.value)
        translationY = (start.y - own.y) * (1 - part.value)
    }
}

private class Place {
    var where: LayoutCoordinates? = null // why: it is only read while something is drawn
}

private const val MOST = 3
