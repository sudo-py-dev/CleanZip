package com.cleanfolder.app.office

import androidx.compose.foundation.gestures.Scrollable2DState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size

/** What of a sheet is on the screen. Without more words all of it is in dots, and [away] is how far the sheet has moved. */
internal class GridPlace(
    val sizes: GridSizes,
    private val density: Float,
    near: Float = 1f,
    away: Offset = Offset.Zero,
) {
    var near by mutableFloatStateOf(near.coerceIn(FARTHEST, CLOSEST)) // why: two fingers change it
        private set
    var away by mutableStateOf(away) // why: one finger changes it
        private set

    /** In pixels. */
    var screen by mutableStateOf(Size.Zero) // why: it is known when the page was measured

    /** So many pixels has a dot. */
    val scale get() = density * near
    val wide get() = screen.width / scale
    val high get() = screen.height / scale
    private val isRtl = sizes.shape.isRtl

    /** The numbers of the lines stand in here, and the letters above. */
    val headWide =
        sizes.rows
            .toString()
            .length
            .coerceAtLeast(2) * DIGIT + DIGIT * 2

    /** What stays still, unless it would take the whole screen. */
    val stillColumns get() = sizes.shape.stillColumns.takeIf { headWide + sizes.start(it) < wide * MOST_STILL } ?: 0
    val stillRows get() = sizes.shape.stillRows.takeIf { HEAD + sizes.top(it) < high * MOST_STILL } ?: 0

    val drag =
        Scrollable2DState { by ->
            val before = away
            moveTo(away - Offset(if (isRtl) -by.x else by.x, by.y) / scale)
            val went = (before - away) * scale
            Offset(if (isRtl) -went.x else went.x, went.y)
        }

    private fun moveTo(place: Offset) {
        val x = (sizes.width + headWide + SPARE - wide).coerceAtLeast(0f)
        val y = (sizes.height + HEAD + SPARE - high).coerceAtLeast(0f)
        away = Offset(place.x.coerceIn(0f, x), place.y.coerceIn(0f, y))
    }

    /** From the corner where the reading begins. */
    private fun fromCorner(at: Offset) = Offset(if (isRtl) screen.width - at.x else at.x, at.y)

    /** What is under the fingers stays there. */
    fun pinch(
        change: Float,
        at: Offset,
        pan: Offset,
    ) {
        val finger = fromCorner(at)
        val before = finger / scale
        near = (near * change).coerceIn(FARTHEST, CLOSEST)
        val went = Offset(if (isRtl) -pan.x else pan.x, pan.y)
        moveTo(away + before - (finger + went) / scale)
    }

    /** Null: it is on the letters or the numbers at the edge. */
    fun cellAt(at: Offset): Pair<Int, Int>? {
        val place = fromCorner(at) / scale - Offset(headWide, HEAD)
        if (place.x < 0 || place.y < 0) return null
        val x = if (place.x < sizes.start(stillColumns)) place.x else place.x + away.x
        val y = if (place.y < sizes.top(stillRows)) place.y else place.y + away.y
        return sizes.rowAt(y) to sizes.columnAt(x)
    }

    /** In the middle of the screen, if it is not there already. */
    fun show(
        row: Int,
        column: Int,
    ) {
        val (x, y) = sizes.start(column) - away.x to sizes.top(row) - away.y
        val isSeen =
            (column < stillColumns || (x >= sizes.start(stillColumns) && x < (wide - headWide) * SEEN)) &&
                (row < stillRows || (y >= sizes.top(stillRows) && y < (high - HEAD) * SEEN))
        if (!isSeen) moveTo(Offset(sizes.start(column) - wide / 3, sizes.top(row) - high / 3))
    }

    companion object {
        /** A turn of the phone changes neither how near it is nor where. */
        fun saver(
            sizes: GridSizes,
            density: Float,
        ) = Saver<GridPlace, FloatArray>({ floatArrayOf(it.near, it.away.x, it.away.y) }) { (near, x, y) ->
            GridPlace(sizes, density, near, Offset(x, y))
        }

        const val HEAD = 22f
        private const val DIGIT = 8f
        private const val SPARE = 40f
        private const val MOST_STILL = 0.7f
        private const val SEEN = 0.8f
        private const val FARTHEST = 0.35f
        private const val CLOSEST = 4f
    }
}
