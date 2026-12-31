package com.cleanzip.app.tools

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.toSize
import com.cleanzip.app.R
import com.cleanzip.app.desk.Measured
import com.cleanzip.app.engine.Benchmark
import com.cleanzip.app.live.barPath
import com.cleanzip.app.ui.theme.KindColors
import com.cleanzip.app.ui.theme.Motion
import com.cleanzip.app.ui.theme.Space
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.log10
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/** From 0 to 1. */
internal val Measured.part get() = rays.size / Benchmark.RAYS.toFloat()

/** The bar grows down over the page. What is in it has its full size from the beginning. */
@Composable
internal fun Modifier.opens(
    high: Dp,
    open: State<Float>,
): Modifier {
    val color = MaterialTheme.colorScheme.primary
    return drawBehind { drawPath(barPath(open.value, size, this), color) }.layout { inner, limits ->
        val whole = high.roundToPx()
        val placed = inner.measure(Constraints.fixed(limits.maxWidth, whole))
        val now = (whole * open.value.coerceAtLeast(0f)).roundToInt()
        layout(placed.width, now) { placed.place(0, now - whole) }
    }
}

/** On a phone that lies on its side it grows from the start. */
@Composable
internal fun Modifier.opensSideways(
    wide: Dp,
    open: State<Float>,
): Modifier {
    val color = MaterialTheme.colorScheme.primary
    return drawBehind { drawRect(color) }.clipToBounds().layout { inner, limits ->
        val whole = wide.roundToPx()
        val placed = inner.measure(Constraints.fixed(whole, limits.maxHeight))
        val now = (whole * open.value.coerceAtLeast(0f)).roundToInt()
        layout(now, placed.height) { placed.placeRelative(now - whole, 0) }
    }
}

/** The rays, and under them what happens now. [onDial] gets the place in the middle that is free for the dial. */
@Composable
internal fun Print(
    measured: Measured,
    open: State<Float>,
    onDial: (Rect) -> Unit,
) = Column(
    Modifier.fillMaxSize().padding(horizontal = Space.l).padding(bottom = Space.m),
    Arrangement.spacedBy(Space.xs),
    Alignment.CenterHorizontally,
) {
    val seen = Modifier.graphicsLayer { alpha = (open.value * 3 - 2).coerceIn(0f, 1f) }
    val place =
        Modifier.onGloballyPositioned {
            val whole = Rect(it.positionInRoot(), it.size.toSize())
            onDial(Rect(whole.center, whole.minDimension * DIAL / 2))
        }
    Rays(measured, seen.weight(1f).fillMaxWidth().then(place))
    val now =
        when {
            measured.speed != null -> R.string.your_print
            measured.rays.size < Benchmark.RAYS / 2 -> R.string.work_compressing
            else -> R.string.work_extract
        }
    Crossfade(now, seen.semantics { liveRegion = LiveRegionMode.Polite }, label = "now") {
        Text(
            stringResource(it),
            Modifier.fillMaxWidth(),
            MaterialTheme.colorScheme.onPrimary,
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.titleSmall,
        )
    }
}

/** Each ray is one moment that was measured: the faster it was, the longer. White for compressing, green for extracting. */
@Composable
private fun Rays(
    measured: Measured,
    modifier: Modifier,
) {
    // What was there sinks back before new rays come, so the old ones stay in it until then
    val lengths = remember { FloatArray(Benchmark.RAYS) }
    measured.rays.forEachIndexed { n, speed -> lengths[n] = lengthOf(speed) }
    val count = measured.rays.size.toFloat()
    val before = remember { floatArrayOf(count) }
    val isNew = count < before[0]
    SideEffect { before[0] = count }
    val shown = animateFloatAsState(count, if (isNew) Motion.calm() else Motion.glide(), label = "rays")
    val white = MaterialTheme.colorScheme.onPrimary
    Canvas(modifier) {
        val whole = size.minDimension / 2
        val from = whole * (DIAL + GAP)
        val most = whole - from
        val line = (whole * THIN).coerceAtLeast(Space.hair.toPx())
        repeat(Benchmark.RAYS) { n ->
            val out = (shown.value - n).coerceIn(0f, 1f)
            // The newest ones stand out a little, like a hand of a clock
            val lead = if (measured.isRunning) (1 - abs(shown.value - n - 1) / 2).coerceAtLeast(0f) * LEAD else 0f
            val color = if (n < Benchmark.RAYS / 2) white else KindColors.onBar
            val angle = ((n + 0.5f) / Benchmark.RAYS * 2 * PI - PI / 2).toFloat()
            val way = Offset(cos(angle), sin(angle))
            val dot = way * from
            drawLine(white.copy(alpha = REST), center + dot, center + dot * DOT, line, StrokeCap.Round)
            if (out == 0f) return@repeat
            val end = from + most * min(lengths[n] + lead, 1f) * out
            drawLine(color, center + dot, center + way * end, line, StrokeCap.Round)
        }
    }
}

/** The same speed has the same length on every phone. Ten times as fast is not ten times as long, or it would not fit. */
private fun lengthOf(speed: Long) = ((log10(speed.coerceAtLeast(1) / SLOWEST)) / STEPS).toFloat().coerceIn(SHORT, 1f)

/** Of the whole print, how much is the dial. */
private const val DIAL = 0.42f
private const val GAP = 0.05f
private const val THIN = 0.022f
private const val LEAD = 0.15f
private const val REST = 0.25f
private const val DOT = 1.01f
private const val SHORT = 0.08f
private const val SLOWEST = 1_000_000.0
private const val STEPS = 2.7
