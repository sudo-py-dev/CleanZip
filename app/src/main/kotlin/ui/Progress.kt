package com.cleanfolder.app.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import com.cleanfolder.app.ui.theme.Motion
import com.cleanfolder.app.ui.theme.Space

/**
 * Work comes in steps, what is shown runs from one to the next: it keeps its speed, and never swings back.
 * Less than before is new work, and starts there at once. For the percent and every number beside the bar too.
 */
@Composable
fun gliding(step: Float): State<Float> {
    val before = remember { floatArrayOf(step) }
    val isNew = step < before[0]
    SideEffect { before[0] = step }
    return animateFloatAsState(step, if (isNew) snap() else Motion.glide(), label = "glide")
}

/** How far the work is, [part] from 0 to 1. The only progress bar of the app. */
@Composable
fun SmoothBar(
    part: Float,
    modifier: Modifier = Modifier,
) {
    val shown = gliding(part)
    LinearProgressIndicator({ shown.value }, modifier.fillMaxWidth(), gapSize = Space.none) {}
}
