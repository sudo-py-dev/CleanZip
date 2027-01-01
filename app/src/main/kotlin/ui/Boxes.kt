package com.cleanfolder.app.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import com.cleanfolder.app.ui.theme.Motion

/** The boxes of a list are only there while a person chooses. One value for all lines, so they come together. */
@Composable
fun boxesOf(isChoosing: Boolean): State<Float> =
    animateFloatAsState(if (isChoosing) 1f else 0f, Motion.calm(), label = "boxes")

/** The end of a line. It makes room as the box comes, and the name has it all when there is none. */
@Composable
fun ComingBox(
    part: State<Float>,
    box: @Composable () -> Unit,
) {
    val isThere by remember(part) { derivedStateOf { part.value > 0f } }
    Box(
        Modifier
            .layout { thing, room ->
                val placed = thing.measure(room)
                layout((placed.width * part.value).toInt(), placed.height) { placed.placeRelative(0, 0) }
            }.graphicsLayer { alpha = part.value },
    ) { if (isThere) box() }
}
