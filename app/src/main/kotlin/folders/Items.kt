package com.cleanzip.app.folders

import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import com.cleanzip.app.desk.DeskState
import com.cleanzip.app.files.Item
import com.cleanzip.app.files.Kind
import com.cleanzip.app.ui.boxesOf
import com.cleanzip.app.ui.theme.Motion
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File

@Composable
internal fun Items(
    items: List<Item>,
    way: Way,
    state: DeskState,
    actions: FoldersActions,
    modifier: Modifier,
) {
    val list = rememberLazyListState()
    val boxes = boxesOf(state.picked != null)
    val opened = state.opened
    // The photos come a moment later, and then it grows once more
    LaunchedEffect(opened?.item, opened?.inside != null, opened?.pictures.isNullOrEmpty()) {
        if (opened?.inside == null) return@LaunchedEffect
        // After a turn of the phone it can be far below
        val isInSight = list.layoutInfo.visibleItemsInfo.any { it.key == opened.item.path }
        if (!isInSight) list.scrollToItem(lineOf(items, opened.item).coerceAtLeast(0))
        list.follow(opened.item.path)
    }
    val made = state.fresh?.first
    LaunchedEffect(made, items.any { it.file == made }) {
        val at = made?.let { lineOf(items, it) } ?: -1
        if (at >= 0 && list.layoutInfo.visibleItemsInfo.none { it.index == at }) list.animateScrollToItem(at)
    }
    LazyColumn(modifier, list) {
        if (state.folder != null) item(UP) { UpRow(way, state, actions) }
        items(items, key = { it.file.path }, contentType = { it.kind == Kind.ARCHIVE }) { item ->
            if (item.kind == Kind.ARCHIVE && state.picked == null) {
                ArchiveRow(
                    item,
                    state,
                    actions,
                    boxes,
                    Modifier.animateItem(placementSpec = Motion.open()),
                )
            } else {
                ItemRow(item, state, actions, boxes, Modifier.animateItem(placementSpec = Motion.open()))
            }
        }
    }
}

private const val UP = "up"

/** The way up is the first line. */
private fun lineOf(
    items: List<Item>,
    file: File,
): Int = items.indexOfFirst { it.file == file }.let { if (it < 0) it else it + 1 }

/** The archive opens downward, so near the bottom the list comes up with it. A finger on the list stops that. */
private suspend fun LazyListState.follow(key: String) {
    withTimeoutOrNull(Motion.OPEN_MILLIS) {
        snapshotFlow { hiddenPart(key) }.collect { if (it > 0) scrollBy(it.toFloat()) }
    }
}

/** So much is below the edge, but never more than what lets its cover stay in sight. */
private fun LazyListState.hiddenPart(key: String): Int {
    val row = layoutInfo.visibleItemsInfo.find { it.key == key } ?: return 0
    val below = row.offset + row.size - layoutInfo.viewportEndOffset + layoutInfo.afterContentPadding
    return minOf(below, row.offset)
}
