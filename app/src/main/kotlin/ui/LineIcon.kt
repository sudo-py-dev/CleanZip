package com.cleanzip.app.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.LayoutDirection
import com.cleanzip.app.ui.theme.Motion
import com.cleanzip.app.ui.theme.Size

/** Three lines, each from x, y to x, y in a square of 24. They run from one icon into the next. */
enum class Lines(
    vararg val ends: Float,
) {
    MENU(3f, 6f, 21f, 6f, 3f, 12f, 21f, 12f, 3f, 18f, 21f, 18f),
    CROSS(5.5f, 5.5f, 18.5f, 18.5f, 12f, 12f, 12f, 12f, 5.5f, 18.5f, 18.5f, 5.5f),
    BACK(4f, 12f, 11.5f, 4.5f, 4f, 12f, 20f, 12f, 4f, 12f, 11.5f, 19.5f),
}

@Composable
internal fun LineIcon(
    lines: Lines,
    name: String,
    onClick: () -> Unit,
) = IconButton(onClick, Modifier.size(Size.touchMin).semantics { contentDescription = name }) {
    val turns = LocalArrival.current?.turnsMenu == true
    // why: the first picture is the icon of the page before, and then it turns
    var shown by remember { mutableStateOf(if (turns) lines.other else lines) }
    LaunchedEffect(lines) { shown = lines }
    val ends = shown.ends.map { animateFloatAsState(it, Motion.soft(), label = "line") }
    val color = LocalContentColor.current
    Canvas(Modifier.size(Size.icon)) {
        val one = size.width / BOX
        val isTurned = layoutDirection == LayoutDirection.Rtl
        val at = { n: Int ->
            val x = ends[n].value * one
            Offset(if (isTurned) size.width - x else x, ends[n + 1].value * one)
        }
        for (n in ends.indices step 4) drawLine(color, at(n), at(n + 2), one * 2, StrokeCap.Round)
    }
}

/** What it was on the page before. */
private val Lines.other get() = if (this == Lines.MENU) Lines.BACK else Lines.MENU

private const val BOX = 24f
