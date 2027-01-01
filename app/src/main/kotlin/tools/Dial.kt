package com.cleanfolder.app.tools

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import com.cleanfolder.app.R
import com.cleanfolder.app.desk.Measured
import com.cleanfolder.app.ui.numberText
import com.cleanfolder.app.ui.theme.Corner
import com.cleanfolder.app.ui.theme.Motion
import com.cleanfolder.app.ui.theme.Space
import kotlin.math.roundToInt

/** Below this the button is at home, and the dial is not there. */
internal const val LEAVES = 0.02f

/** The button on its way up: at the [button] it still looks like it, at the [place] it is round, light and counts. */
@Composable
internal fun Dial(
    measured: Measured,
    open: State<Float>,
    button: () -> Rect,
    place: () -> Rect,
) {
    val isAway by remember(open) { derivedStateOf { open.value > LEAVES } }
    if (!isAway) return
    val colors = MaterialTheme.colorScheme
    val scale = LocalDensity.current.fontScale
    val speed = measured.speed
    val number by animateFloatAsState(
        if (speed != null) speed.points.toFloat() else (measured.rays.lastOrNull() ?: 0L) / MEGA,
        Motion.glide(),
        label = "number",
    )
    Column(
        Modifier
            .layout { inner, limits ->
                val now = lerp(button(), place(), open.value.coerceIn(0f, 1f))
                val placed = inner.measure(Constraints.fixed(now.width.roundToInt(), now.height.roundToInt()))
                layout(limits.maxWidth, limits.maxHeight) {
                    if (now.width > 0f) placed.place(now.left.roundToInt(), now.top.roundToInt())
                }
            }.drawBehind {
                val far = open.value.coerceIn(0f, 1f)
                val round = lerp(Corner.control.toPx(), size.minDimension / 2, far)
                drawRoundRect(
                    lerp(colors.primary, colors.background, (far * 1.6f - 0.5f).coerceIn(0f, 1f)),
                    cornerRadius = CornerRadius(round),
                )
            }.graphicsLayer { alpha = (open.value * 3 - 2).coerceIn(0f, 1f) }
            .padding(horizontal = Space.m),
        Arrangement.Center,
        Alignment.CenterHorizontally,
    ) {
        Text(
            numberText(number, isWhole = speed != null),
            Modifier.weight(3f, fill = false),
            colors.secondary,
            autoSize =
                TextAutoSize.StepBased(
                    (SMALLEST / scale).sp,
                    MaterialTheme.typography.headlineLarge.fontSize,
                    1.sp,
                ),
            maxLines = 1,
            style = MaterialTheme.typography.headlineLarge.copy(lineHeight = TextUnit.Unspecified),
        )
        Crossfade(
            if (speed != null) R.string.points else R.string.mega_a_second,
            Modifier.weight(2f, fill = false),
            label = "unit",
        ) {
            Text(
                stringResource(it),
                color = colors.secondary,
                autoSize =
                    TextAutoSize.StepBased(
                        (SMALLEST / scale).sp,
                        MaterialTheme.typography.titleSmall.fontSize,
                        1.sp,
                    ),
                maxLines = 1,
                style = MaterialTheme.typography.titleSmall.copy(lineHeight = TextUnit.Unspecified),
            )
        }
    }
}

/** The dial does not grow with big text, so what is in it finds its own size. */
private const val SMALLEST = 8
private const val MEGA = 1_000_000f
