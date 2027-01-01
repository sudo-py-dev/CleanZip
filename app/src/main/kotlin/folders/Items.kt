package com.cleanzip.app.folders

import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalWindowInfo
import com.cleanzip.app.desk.DeskState
import com.cleanzip.app.files.Item
import com.cleanzip.app.ui.boxesOf
import com.cleanzip.app.ui.roomBelow
import com.cleanzip.app.ui.theme.Motion
import com.cleanzip.app.ui.theme.Size
import java.io.File

@Composable
internal fun Items(
    items: List<Item>,
    way: Way,
    state: DeskState,
    actions: FoldersActions,
    list: LazyListState,
    modifier: Modifier,
) {
    val boxes = boxesOf(state.picked != null)
    val made = state.fresh?.first
    val columns = ((LocalWindowInfo.current.containerDpSize.width) / Size.wallMin).toInt().coerceAtLeast(2)
    LaunchedEffect(made, items.any { it.file == made }) {
        val at = made?.let { lineOf(items, it) } ?: -1
        if (at >= 0 && list.layoutInfo.visibleItemsInfo.none { it.index == at }) list.animateScrollToItem(at)
    }
    LazyColumn(modifier, list, roomBelow()) {
        if (state.folder != null) item(UP) { UpRow(way, state, actions) }
        if (state.group != null) item(UP) { GroupRow(state.group, items, actions.onPickAll) }
        if (state.group?.isSeen == true) return@LazyColumn wall(items, columns, state, actions, boxes)
        items(items, key = { it.file.path }) { item ->
            ItemRow(item, state, actions, boxes, Modifier.animateItem(placementSpec = Motion.open()))
        }
    }
}

private const val UP = "up"

/** The way up is the first line. */
private fun lineOf(
    items: List<Item>,
    file: File,
): Int = items.indexOfFirst { it.file == file }.let { if (it < 0) it else it + 1 }
