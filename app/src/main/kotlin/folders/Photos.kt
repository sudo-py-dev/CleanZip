package com.cleanzip.app.folders

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.cleanzip.app.R
import com.cleanzip.app.desk.Opened
import com.cleanzip.app.desk.Shot
import com.cleanzip.app.ui.theme.Corner
import com.cleanzip.app.ui.theme.Motion
import com.cleanzip.app.ui.theme.Size
import com.cleanzip.app.ui.theme.Space

/** The first photos of the archive. Each gets its check mark when it is out. */
@Composable
internal fun Photos(opened: Opened) =
    Row(
        Modifier.fillMaxWidth().padding(horizontal = Space.l, vertical = Space.s).height(Size.picture),
        Arrangement.spacedBy(Space.s),
    ) {
        opened.pictures.forEach { shot ->
            Photo(shot, opened.isOut(shot.index), Modifier.weight(1f))
        }
    }

/** The files come out in the order of their numbers. */
internal fun Opened.isOut(index: Int): Boolean {
    val at = work?.reached ?: return false
    return index < at && (chosen.isEmpty() || index in chosen)
}

@Composable
private fun Photo(
    shot: Shot,
    isOut: Boolean,
    modifier: Modifier,
) {
    var isIn by remember { mutableStateOf(false) } // why: it comes in only once
    LaunchedEffect(shot) { isIn = true }
    val picture = remember(shot) { shot.picture.asImageBitmap() }
    AnimatedVisibility(isIn, modifier, enter = scaleIn(Motion.open(), FROM)) {
        Box(Modifier.clip(RoundedCornerShape(Corner.picture))) {
            // The lines under it say the names
            Image(picture, contentDescription = null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            Box(Modifier.align(Alignment.BottomEnd).padding(Space.xs)) {
                androidx.compose.animation.AnimatedVisibility(isOut, enter = scaleIn(Motion.touch())) { DoneMark() }
            }
        }
    }
}

private const val FROM = 0.6f

@Composable
internal fun DoneMark() {
    val colors = MaterialTheme.colorScheme
    Box(Modifier.size(Size.check).background(colors.tertiary, CircleShape), Alignment.Center) {
        Icon(painterResource(R.drawable.ic_check), null, Modifier.padding(Space.hair).fillMaxSize(), colors.onTertiary)
    }
}
