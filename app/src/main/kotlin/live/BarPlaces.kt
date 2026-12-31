package com.cleanzip.app.live

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Density
import com.cleanzip.app.ui.BIG_TEXT
import com.cleanzip.app.ui.theme.Size
import com.cleanzip.app.ui.theme.Space
import kotlin.math.PI
import kotlin.math.sin

/** How high the bar is, in pixels. */
internal class BarHeights(
    density: Density,
    /** Until where the bar of the phone reaches. */
    val top: Float,
    /** The title when it has a line of its own, or 0. */
    val titleLine: Float,
    val word: Float,
) {
    private val tool = with(density) { Size.tool.toPx() }
    private val space = with(density) { Space.s.toPx() }
    private val line = with(density) { Size.touchMin.toPx() }
    val bar = with(density) { Size.bar.toPx() }
    val closed = top + bar + titleLine

    /** The files, then the tools with their words, on a curve. */
    val files = closed + line / 2
    val tools = closed + line + space + tool / 2
    val curve = space * 1.5f
    val words = tools + tool / 2 + space + word / 2
    val more = words + word / 2 + curve + space - closed
    val ring = closed + space + with(density) { Size.ring.toPx() } / 2
}

@Composable
internal fun heights(): BarHeights {
    val density = LocalDensity.current
    val type = MaterialTheme.typography
    val top = WindowInsets.safeDrawing.getTop(density).toFloat()
    val wide = LocalWindowInfo.current.containerSize.width
    return with(density) {
        // With big text or on a narrow phone the title has its own line under the icons, or no word of it could be read
        val isLower = fontScale >= BIG_TEXT || wide.toDp() < Size.narrow
        val title = if (isLower) type.titleLarge.lineHeight.toPx() + Space.s.toPx() else 0f
        BarHeights(this, top, title, type.labelMedium.lineHeight.toPx())
    }
}

/**
 * Everything in the bar has a place in the closed bar and one in the open bar, and the ring in the middle swallows it.
 * Two numbers, [Live.open] and [Live.ring], lead all of them, so they go together and rest together. In pixels.
 */
internal class BarPlaces(
    private val live: Live,
    private val heights: BarHeights,
    density: Density,
    private val left: Float,
    private val wide: Float,
    private val isTurned: Boolean,
    private val tools: List<Tool>,
) {
    private val shown = tools.filterNot { it.isShy }
    private val touch = with(density) { Size.touchMin.toPx() }
    private val badge = with(density) { Size.badge.toPx() }
    private val edge = with(density) { Space.xs.toPx() }
    private val hand = minOf(wide, with(density) { Size.contentMax.toPx() })
    val open get() = live.open.value
    val ring get() = live.ring.value

    /** For one word, so that it does not touch the next one. */
    val wordWide = (hand / maxOf(shown.size, FEWEST) - edge).toInt()
    private val middle = Offset(left + wide / 2, heights.ring)

    private fun at(
        x: Float,
        y: Float,
    ) = Offset(left + if (isTurned) wide - x else x, y)

    /** From the end of the bar: More is 0. */
    private fun inBar(n: Int) = at(wide - edge - touch * (n + 0.5f), heights.top + heights.bar / 2)

    private fun onCurve(
        tool: Int,
        y: Float,
    ): Offset {
        val n = shown.indexOf(tools[tool]).toFloat()
        val half = (shown.size - 1) / 2f
        val far = if (half == 0f) 0f else (n - half) / half
        return at((wide - hand) / 2 + hand * (n + 0.5f) / shown.size, y + heights.curve * (1f - far * far))
    }

    private fun closed(n: Int) = inBar(if (tools[n].isExtra) 0 else tools.drop(n).count { !it.isExtra })

    fun tool(n: Int): Offset {
        val inOpen = if (tools[n].isShy) closed(n) else onCurve(n, heights.tools)
        return lerp(lerp(closed(n), inOpen, open), middle, ring)
    }

    fun word(n: Int) = lerp(onCurve(n, heights.words), middle, ring)

    /** It grows out of the main tool. */
    val center get() = lerp(tool(tools.indexOfFirst { it.isMain }.coerceAtLeast(0)), middle, ring)

    /** Hide is at -1, Stop at 1. */
    fun side(
        which: Int,
        out: Float,
        y: Float = 0f,
    ) = lerp(middle, at(wide / 2 + which * hand * SIDE, heights.ring), out).let { it.copy(y = it.y + y) }

    fun flight(it: Flight): Offset {
        val part = it.part.value
        val goal = Offset(left + wide / 2 + it.slot.value * (badge + edge), heights.files)
        val start = it.from - live.origin + Offset(badge / 2, badge / 2)
        val rise = sin(part.coerceIn(0f, 1f) * PI.toFloat()) * badge / 2
        return lerp(lerp(start, goal, part) - Offset(0f, rise), middle, ring)
    }

    private companion object {
        const val FEWEST = 3
        const val SIDE = 0.35f
    }
}

/** Its middle stands at [place]. Only the drawing moves, so nothing is measured again. */
internal fun Modifier.middleAt(
    place: () -> Offset,
    look: GraphicsLayerScope.() -> Unit = {},
) = graphicsLayer {
    val now = place()
    translationX = now.x - size.width / 2
    translationY = now.y - size.height / 2
    look()
}
