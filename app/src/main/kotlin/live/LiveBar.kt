package com.cleanzip.app.live

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.zIndex
import com.cleanzip.app.desk.DeskState
import com.cleanzip.app.desk.Job
import com.cleanzip.app.ui.BarTitle
import com.cleanzip.app.ui.LineIcon
import com.cleanzip.app.ui.Lines
import com.cleanzip.app.ui.theme.Motion
import com.cleanzip.app.ui.theme.Size
import com.cleanzip.app.ui.theme.Space
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

/** What a person can do in the bar beside the tools. */
class BarActions(
    val lines: Lines,
    /** What the three lines do. */
    val linesName: String,
    val onLines: () -> Unit,
    val onStop: (Job) -> Unit,
)

/** Sideways there is no room for more than a bar. */
@Composable
internal fun Live.stage(state: DeskState): Stage {
    val high =
        with(LocalDensity.current) {
            LocalWindowInfo.current.containerSize.height
                .toDp()
        }
    return if (high < Size.roomy) Stage.SHUT else stageOf(state)
}

/**
 * The bar at the top. When files are chosen it opens: their icons rise into it, and the tools swing down out of their
 * places onto a curve. The one that is pressed swallows the others, and becomes the ring that shows the work.
 */
@Composable
internal fun LiveBar(
    title: String,
    /** Under the title, or null. */
    about: String?,
    live: Live,
    state: DeskState,
    tools: List<Tool>,
    actions: BarActions,
    more: @Composable () -> Unit,
) {
    val stage = live.stage(state)
    Follow(live, state, stage)
    val colors = MaterialTheme.colorScheme
    val heights = heights()
    val back = colors.primary
    Box(
        Modifier
            .zIndex(1f)
            .layout { inner, limits ->
                val high = (heights.closed + heights.more * live.open.value.coerceAtLeast(0f)).roundToInt()
                val placed = inner.measure(Constraints.fixed(limits.maxWidth, high))
                layout(placed.width, high) { placed.place(0, 0) }
            }.onPlaced { live.origin = it.positionInRoot() }
            .drawBehind {
                val path = barPath(live.open.value, size, this)
                // Soft, and only while it hangs over the list. Android's own shadow has corners under a curve
                val soft = SHADE * live.open.value.coerceIn(0f, 1f)
                for (n in 1..SHADES) translate(top = Space.hair.toPx() * n) { drawPath(path, Color.Black, soft) }
                drawPath(path, back)
            },
    ) {
        CompositionLocalProvider(LocalContentColor provides colors.onPrimary) {
            BoxWithConstraints(
                Modifier.fillMaxWidth().wrapContentHeight(Alignment.Top, unbounded = true),
                AbsoluteAlignment.TopLeft,
            ) {
                val density = LocalDensity.current
                val turn = LocalLayoutDirection.current
                val sides = WindowInsets.safeDrawing
                val left = sides.getLeft(density, turn).toFloat()
                val wide = constraints.maxWidth - left - sides.getRight(density, turn)
                val places = BarPlaces(live, heights, density, left, wide, turn == LayoutDirection.Rtl, tools)
                BarLine(title, about, tools.count { !it.isExtra }, heights, actions, more)
                Tools(tools, live, places, stage)
                Work(live, state, stage, places, actions)
                live.flights.forEachIndexed { n, it ->
                    key(it.key) { Flying(it, n - (live.flights.size - 1) / 2f, places) }
                }
            }
        }
    }
}

private const val SHADES = 4
private const val SHADE = 0.05f

/** What stays where it is: the three lines, the title and the three dots. */
@Composable
private fun BarLine(
    title: String,
    about: String?,
    slots: Int,
    heights: BarHeights,
    actions: BarActions,
    more: @Composable () -> Unit,
) {
    val sides = WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top)
    Column(Modifier.fillMaxWidth().windowInsetsPadding(sides)) {
        val isLower = heights.titleLine > 0f
        Row(
            Modifier.fillMaxWidth().height(Size.bar).padding(horizontal = Space.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LineIcon(actions.lines, actions.linesName, actions.onLines)
            if (isLower) {
                Spacer(Modifier.weight(1f))
            } else {
                // The tools have left the closed bar while there is something to say about the work
                val end = if (about == null) Size.touchMin * slots else Space.none
                Column(Modifier.weight(1f).padding(start = Space.s, end = end)) {
                    BarTitle(title, Modifier, lines = if (about == null) 2 else 1)
                    if (about != null) Word(about, TextAlign.Start)
                }
            }
            more()
        }
        if (isLower) BarTitle(title, Modifier.fillMaxWidth().padding(horizontal = Space.l), lines = 1)
    }
}

/** Brings the bar to the [stage], and lets the icons rise. */
@Composable
private fun Follow(
    live: Live,
    state: DeskState,
    stage: Stage,
) {
    val scope = rememberCoroutineScope()
    val job = state.nextJob
    SideEffect { if (stage == Stage.WORKING && job != null) live.show(job.id) }
    LaunchedEffect(stage) { live.moveTo(stage) }
    LaunchedEffect(stage, state.picked, state.opened?.chosen) {
        withFrameNanos { } // the lines know now that they are chosen
        if (stage == Stage.CHOOSING || stage == Stage.SHUT) live.follow(scope, stage == Stage.CHOOSING)
    }
    LaunchedEffect(stage, live.shown) {
        if (stage != Stage.DONE) return@LaunchedEffect
        delay(Motion.DONE_MILLIS)
        live.hide(live.shown)
    }
}
