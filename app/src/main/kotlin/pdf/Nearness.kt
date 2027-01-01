package com.cleanfolder.app.pdf

import androidx.compose.foundation.gestures.Scrollable2DState
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.ui.geometry.Offset
import kotlin.math.roundToInt

/** How close the person looks at the pages, and how far they are moved to the side. The [list] knows the height. */
internal class Nearness(
    val list: LazyListState,
    // Names of their own, or the finger below would go on from the first place each time
    firstScale: Float = 1f,
    firstSide: Float = 0f,
) {
    private val near = mutableFloatStateOf(firstScale)
    private val away = mutableFloatStateOf(firstSide)
    val scale get() = near.floatValue

    /** Where the pages begin. Never right of the edge of the screen. */
    val side get() = away.floatValue
    val isClose get() = scale > 1f

    /** One finger, when the pages are wider than the screen. */
    val drag =
        Scrollable2DState { by ->
            val x =
                moveTo(
                    side + by.x,
                    list.layoutInfo.viewportSize.width
                        .toFloat(),
                )
            Offset(x, -list.dispatchRawDelta(-by.y))
        }

    /** What is [at] the fingers stays there. */
    fun pinch(
        change: Float,
        at: Offset,
        pan: Offset,
        width: Float,
    ) {
        val new = (scale * change).coerceIn(1f, CLOSEST)
        val real = new / scale
        near.floatValue = new
        moveTo(at.x + pan.x - (at.x - side) * real, width)
        val y = at.y - list.layoutInfo.beforeContentPadding
        val into = (y + list.firstVisibleItemScrollOffset) * real - y - pan.y
        list.requestScrollToItem(list.firstVisibleItemIndex, into.roundToInt())
    }

    /** Gives how far it really went. */
    private fun moveTo(
        side: Float,
        width: Float,
    ): Float {
        val before = this.side
        away.floatValue = side.coerceIn(width - width * scale, 0f)
        return this.side - before
    }

    /** Two touches: closer, or back to the whole page. */
    fun turn(
        at: Offset,
        width: Float,
    ) = pinch(if (isClose) 1f / scale else CLOSER, at, Offset.Zero, width)

    /** This place of a page stands in the upper middle of the screen. All of it is in pixels, as big as it is now. */
    fun showAt(
        page: Int,
        place: Offset,
    ) {
        val screen = list.layoutInfo.viewportSize
        if (isClose) moveTo(screen.width / 2 - place.x, screen.width.toFloat())
        list.requestScrollToItem(page, (place.y - screen.height * UPPER).roundToInt())
    }

    /** A link inside the PDF. */
    fun goTo(
        link: PdfLink,
        width: Float,
        leaves: Leaves,
    ) {
        val page = link.page.coerceIn(0, leaves.count - 1)
        val high = leaves.sizeNow(page)?.let { link.top.coerceIn(0f, it.height) * scale * width / it.width } ?: 0f
        list.requestScrollToItem(page, high.roundToInt())
    }

    companion object {
        const val CLOSEST = 8f
        const val CLOSER = 2.5f
        private const val UPPER = 0.3f

        fun saver(list: LazyListState) =
            listSaver<Nearness, Float>({ listOf(it.scale, it.side) }) { Nearness(list, it[0], it[1]) }
    }
}
