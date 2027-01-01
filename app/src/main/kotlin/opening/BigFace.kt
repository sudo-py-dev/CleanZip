package com.cleanfolder.app.opening

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.cleanfolder.app.R
import com.cleanfolder.app.files.Item
import com.cleanfolder.app.files.Kind
import com.cleanfolder.app.ui.KindIcon
import com.cleanfolder.app.ui.theme.KindColors
import com.cleanfolder.app.ui.theme.Motion
import com.cleanfolder.app.ui.theme.Size
import java.io.File

/** A file to show. [name] is what it is called, also when it lies somewhere under another one. */
class Faced(
    val name: String,
    val kind: Kind,
    /** Null: nobody can look into it, as in an archive. */
    val file: File?,
    val time: Long = 0,
)

fun Item.faced() = Faced(file.name, kind, file, time)

/** What is in the file, as big as its place. Without a picture the icon of its kind. */
@Composable
internal fun BigFace(
    of: Faced,
    modifier: Modifier,
    /** Around the icon. */
    paper: Color = MaterialTheme.colorScheme.surfaceContainer,
) {
    val faces = LocalFaces.current
    val face by produceState<Face?>(null, of.file, of.time) {
        value = of.file?.let { faces?.find(of.name, it, isBig = true) }
    }
    Crossfade(face, modifier, Motion.calm(), "face") { now ->
        Box(Modifier.fillMaxSize().background(paper), Alignment.Center) {
            when {
                now == null -> KindIcon(of.kind)
                now.isPreview -> {
                    val shown = remember(now) { now.picture.asImageBitmap() }
                    Image(shown, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                    if (of.kind == Kind.MOVIE) PlayMark()
                }
                else -> AppIcon(now.picture)
            }
        }
    }
}

@Composable
private fun PlayMark() =
    Box(Modifier.size(Size.lead).clip(CircleShape).background(KindColors.shade), Alignment.Center) {
        Icon(painterResource(R.drawable.ic_play), null, Modifier.size(Size.iconSmall), KindColors.onShade)
    }
