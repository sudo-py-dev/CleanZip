package com.cleanfolder.app.desk

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import com.cleanfolder.app.opening.BigFace
import com.cleanfolder.app.opening.Faced
import com.cleanfolder.app.ui.popsIn
import com.cleanfolder.app.ui.theme.Corner
import com.cleanfolder.app.ui.theme.Motion
import com.cleanfolder.app.ui.theme.Space
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import com.cleanfolder.app.ui.theme.Size as Sizes

/** How far the files are in the bin, and its lid on it. */
internal class Falling {
    val files = Animatable(0f)
    val lid = Animatable(0f)

    /** The lid comes while the last file is still on its way, so it is short. */
    suspend fun run() =
        coroutineScope {
            launch { files.animateTo(1f, Motion.soft()) }
            snapshotFlow { files.value }.first { it > NEARLY }
            lid.animateTo(1f, Motion.calm())
        }
}

/** Where a file stands in the bin: how far from the middle, how low, and how it leans. */
private class Spot(
    val side: Dp,
    val top: Dp,
    val leans: Float,
)

private val one = listOf(Spot(0.dp, 10.dp, 3f))
private val two = listOf(Spot(20.dp, 14.dp, 9f), Spot((-18).dp, 10.dp, -8f))
private val three = listOf(Spot(30.dp, 18.dp, 14f), Spot((-30).dp, 16.dp, -13f), Spot(0.dp, 6.dp, 2f))

/** The first files with what is in them, in an open bin. The first of them is in front. */
@Composable
internal fun BinStage(
    things: List<Faced>,
    fall: Falling,
    isRed: Boolean,
) = Box(Modifier.fillMaxWidth().height(Sizes.canStage), Alignment.TopCenter) {
    val colors = MaterialTheme.colorScheme
    val color by animateColorAsState(if (isRed) colors.errorContainer else colors.primary, Motion.calm(), label = "bin")
    val shown = things.take(three.size).asReversed()
    val spots = listOf(one, two, three)[shown.size - 1]
    shown.forEachIndexed { n, thing -> Paper(thing, spots[n], fall, n) }
    val onIt = if (isRed) colors.onErrorContainer else colors.onPrimary
    Canvas(Modifier.align(Alignment.BottomCenter).size(Sizes.canWide, Sizes.canHigh)) { can(color, onIt) }
    Canvas(
        Modifier
            .align(Alignment.BottomCenter)
            .size(Sizes.canWide, Sizes.canHigh)
            .graphicsLayer {
                alpha = (fall.lid.value * 2).coerceIn(0f, 1f)
                translationY = -(1 - fall.lid.value) * size.height / 2
                rotationZ = (1 - fall.lid.value) * LID_LEANS
            },
    ) { lid(color, onIt) }
}

@Composable
private fun Paper(
    thing: Faced,
    spot: Spot,
    fall: Falling,
    /** The ones in front go a little later. */
    turn: Int,
) = Surface(
    Modifier
        .graphicsLayer {
            val part = (fall.files.value * (1 + LATER * 2) - turn * LATER).coerceIn(0f, 1f)
            translationX = spot.side.toPx() * lerp(1f, NEAR, part)
            translationY = lerp(spot.top, Sizes.canStage - Sizes.paperHigh - Space.s, part).toPx()
            rotationZ = spot.leans * (1 - part)
            scaleX = lerp(1f, SMALL, part)
            scaleY = scaleX
            transformOrigin = TransformOrigin(0.5f, 1f)
        }.popsIn()
        .size(Sizes.paperWide, Sizes.paperHigh),
    shape = RoundedCornerShape(Corner.preview),
    border = BorderStroke(Space.hair, MaterialTheme.colorScheme.background),
    shadowElevation = Space.hair,
) { BigFace(thing, Modifier.fillMaxSize(), MaterialTheme.colorScheme.secondaryContainer) }

private fun lerp(
    from: Dp,
    to: Dp,
    part: Float,
) = androidx.compose.ui.unit
    .lerp(from, to, part)

/** It is narrower below, with a rim and three lines. */
private fun DrawScope.can(
    color: Color,
    onIt: Color,
) {
    val rim = size.height * RIM
    val round = size.height * ROUND
    val (left, right) = size.width * IN to size.width * (1 - IN)
    val (low, lowEnd) = size.width * IN_BELOW to size.width * (1 - IN_BELOW)
    val body =
        Path().apply {
            moveTo(left, rim / 2)
            lineTo(right, rim / 2)
            lineTo(lowEnd, size.height - round)
            quadraticTo(lowEnd, size.height, lowEnd - round, size.height)
            lineTo(low + round, size.height)
            quadraticTo(low, size.height, low, size.height - round)
            close()
        }
    drawPath(body, color)
    val line = onIt.copy(alpha = LINE).compositeOver(color)
    listOf(-1, 0, 1).forEach {
        val x = center.x + it * size.width * APART
        drawLine(
            line,
            Offset(x, size.height * LINE_TOP),
            Offset(x, size.height * LINE_END),
            Space.xs.toPx(),
            StrokeCap.Round,
        )
    }
    drawRoundRect(edge(color, onIt), size = Size(size.width, rim), cornerRadius = CornerRadius(rim / 2))
}

/** Over the rim, with its handle on top. */
private fun DrawScope.lid(
    color: Color,
    onIt: Color,
) {
    val high = size.height * RIM
    val handle = Size(size.width * HANDLE, high)
    val round = CornerRadius(high / 2)
    drawRoundRect(color, Offset(center.x - handle.width / 2, -high * HANDLE_UP), handle, round)
    drawRoundRect(edge(color, onIt), Offset(0f, -high * LID_UP), Size(size.width, high), round)
}

private fun edge(
    color: Color,
    onIt: Color,
) = onIt.copy(alpha = EDGE).compositeOver(color)

private const val NEARLY = 0.7f
private const val LATER = 0.15f
private const val NEAR = 0.4f
private const val SMALL = 0.7f
private const val LID_LEANS = 14f
private const val RIM = 0.15f
private const val ROUND = 0.12f
private const val IN = 0.05f
private const val IN_BELOW = 0.13f
private const val LINE = 0.55f
private const val EDGE = 0.2f
private const val APART = 0.16f
private const val LINE_TOP = 0.36f
private const val LINE_END = 0.8f
private const val HANDLE = 0.24f
private const val HANDLE_UP = 1.5f
private const val LID_UP = 0.85f
