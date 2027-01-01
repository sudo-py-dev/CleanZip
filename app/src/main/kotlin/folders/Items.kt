package com.cleanfolder.app.folders

import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalWindowInfo
import com.cleanfolder.app.desk.DeskState
import com.cleanfolder.app.files.Item
import com.cleanfolder.app.ui.boxesOf
import com.cleanfolder.app.ui.roomBelow
import com.cleanfolder.app.ui.theme.Motion
import com.cleanfolder.app.ui.theme.Size

@Composable
internal fun Items(
    items: List<Item>,
    state: DeskState,
    actions: FoldersActions,
    list: LazyListState,
    modifier: Modifier,
) {
    val boxes = boxesOf(state.picked != null)
    val made = state.fresh?.first
    val columns = ((LocalWindowInfo.current.containerDpSize.width) / Size.wallMin).toInt().coerceAtLeast(2)
    LaunchedEffect(made, items.any { it.file == made }) {
        val at = items.indexOfFirst { it.file == made }
        if (at >= 0 && list.layoutInfo.visibleItemsInfo.none { it.index == at }) list.animateScrollToItem(at)
    }
    LazyColumn(modifier, list, roomBelow()) {
        if (state.group != null) item(AMOUNT) { Amount(items) }
        if (state.group?.isSeen == true) return@LazyColumn wall(items, columns, state, actions, boxes)
        items(items, key = { it.file.path }) { item ->
            ItemRow(item, state, actions, boxes, Modifier.animateItem(placementSpec = Motion.open()))
        }
    }
}

private const val AMOUNT = "amount"
