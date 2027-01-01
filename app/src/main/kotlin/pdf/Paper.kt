package com.cleanfolder.app.pdf

import androidx.compose.foundation.gestures.scrollable2D
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import com.cleanfolder.app.ui.pinches
import com.cleanfolder.app.ui.theme.Space

/** The pages below each other. Two fingers bring them closer, and then one finger moves them to all sides. */
@Composable
internal fun Paper(
    leaves: Leaves,
    near: Nearness,
    width: Float,
    /** The bar lies over the pages. */
    top: Dp,
    leaf: @Composable (Int) -> Unit,
) = LazyColumn(
    Modifier
        .fillMaxSize()
        .pinches(near to width) { change, at, pan -> near.pinch(change, at, pan, width) }
        .scrollable2D(near.drag, enabled = near.isClose),
    near.list,
    PaddingValues(top = top, bottom = Space.xl),
    userScrollEnabled = !near.isClose,
) {
    items(leaves.count, key = { it }) { leaf(it) }
}

/** The page that takes the upper middle of the screen. */
internal fun LazyListState.pageNow(): Int {
    val middle = layoutInfo.viewportEndOffset / 3
    return layoutInfo.visibleItemsInfo.firstOrNull { it.offset + it.size > middle }?.index ?: firstVisibleItemIndex
}

/** How far it is from the first page to the last one. */
internal fun LazyListState.part(): Float {
    val all = layoutInfo.totalItemsCount
    if (!canScrollForward && all > 1) return 1f
    val size = layoutInfo.visibleItemsInfo.firstOrNull { it.index == firstVisibleItemIndex }?.size ?: return 0f
    return ((firstVisibleItemIndex + firstVisibleItemScrollOffset / size.toFloat()) / (all - 1)).coerceIn(0f, 1f)
}

/** Where the line of this [page] begins, from the top of the screen. */
internal fun LazyListState.topOf(page: Int): Float {
    val line = layoutInfo.visibleItemsInfo.firstOrNull { it.index == page } ?: return 0f
    return (line.offset - layoutInfo.viewportStartOffset).toFloat()
}
