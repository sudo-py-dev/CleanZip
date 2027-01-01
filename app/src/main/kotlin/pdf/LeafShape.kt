package com.cleanfolder.app.pdf

import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.produceState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.toSize
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest

/** Where the paper is in its line, now. */
internal class LeafShape(
    private val near: Nearness,
) {
    /** How many pixels a point has when the whole page is seen. */
    var fit = 1f // why: the fingers ask for it long after the page was laid out

    /** The space around the paper. */
    var edge = 0f // why: the same
    val scale get() = fit * near.scale
    val from get() = Offset(near.side + edge * near.scale, edge * near.scale)

    fun pointAt(place: Offset) = (place - from) / scale

    /** What of a paper of this [size] is on the screen, in the pixels of the paper. Null: nothing. */
    fun seen(
        page: Int,
        size: Size,
    ): Rect? {
        val all = near.list.layoutInfo
        val line = all.visibleItemsInfo.firstOrNull { it.index == page } ?: return null
        val top = (all.viewportStartOffset - line.offset).toFloat()
        val screen = Rect(Offset(0f, top) - from, all.viewportSize.toSize())
        return screen.intersect(Rect(Offset.Zero, size * scale)).takeIf { it.width >= 1 && it.height >= 1 }
    }
}

/** What the person sees of the page, drawn once more as sharp as the screen. Only when the [whole] is too coarse. */
@Composable
internal fun rememberSharp(
    leaves: Leaves,
    page: Int,
    shape: LeafShape,
    size: Size,
    whole: Bitmap?,
): State<Sharp?> =
    produceState(null, page, shape, size, whole) {
        if (whole == null) return@produceState
        snapshotFlow {
            val scale = shape.scale
            val isCoarse = whole.width < size.width * scale * ENOUGH
            if (isCoarse) shape.seen(page, size)?.let { it to scale } else null
        }.collectLatest { seen ->
            if (seen == null) {
                value = null
                return@collectLatest
            }
            // Not while it moves
            delay(REST_MILLIS)
            val (part, scale) = seen
            leaves.part(page, scale, part)?.let { value = Sharp(it, part * (1 / scale)) }
        }
    }

private const val ENOUGH = 0.95f
private const val REST_MILLIS = 120L
