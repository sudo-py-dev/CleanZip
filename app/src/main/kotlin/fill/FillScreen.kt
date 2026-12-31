package com.cleanzip.app.fill

import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.cleanzip.app.R
import com.cleanzip.app.desk.FillLine
import com.cleanzip.app.desk.Filled
import com.cleanzip.app.desk.Notice
import com.cleanzip.app.desk.NoticeLine
import com.cleanzip.app.files.Fill
import com.cleanzip.app.files.Item
import com.cleanzip.app.ui.ButtonJob
import com.cleanzip.app.ui.Buttons
import com.cleanzip.app.ui.ComesUp
import com.cleanzip.app.ui.IconAction
import com.cleanzip.app.ui.Page
import com.cleanzip.app.ui.WorkButton
import com.cleanzip.app.ui.boxesOf
import com.cleanzip.app.ui.sizeText
import com.cleanzip.app.ui.theme.Motion
import java.io.File

class FillActions(
    val onTurn: (FillLine) -> Unit = {},
    val onTick: (File) -> Unit = {},
    val onTickAll: () -> Unit = {},
    /** A touch on a file, to look at it before it goes. */
    val onLook: (Item) -> Unit = {},
    val onStorage: (File) -> Unit = {},
    val onBin: () -> Unit = {},
    val onDelete: () -> Unit = {},
    val onAgain: () -> Unit = {},
    /** Null: this Android has no way to clear the cache of all apps. */
    val onCache: (() -> Unit)? = null,
    val onEmptyBin: () -> Unit = {},
    /** To the page of Android where the person allows to see how big each app is. */
    val onAllowApps: () -> Unit = {},
    /** To the page of this app in Android. */
    val onApp: (String) -> Unit = {},
    val onBack: () -> Unit = {},
)

/** A line for each kind of file. It fills by how much it takes, and opens in its place. */
@Composable
fun FillScreen(
    filled: Filled,
    notice: Notice?,
    actions: FillActions,
) = Page(
    stringResource(R.string.fill),
    onBack = actions.onBack,
    end = { IconAction(R.drawable.ic_refresh, stringResource(R.string.refresh), onClick = actions.onAgain) },
    foot = {
        if (notice != null) Buttons { NoticeLine(notice) }
        ComesUp(filled.ticked.ifEmpty { null }) { ticked ->
            val size = ticked.sumOf { it.amount ?: 0 }
            val text =
                if (size > 0) {
                    stringResource(R.string.delete_size, ticked.size, sizeText(size))
                } else {
                    stringResource(R.string.delete_count, ticked.size)
                }
            Buttons { WorkButton(ButtonJob(text, R.drawable.ic_delete, onPress = actions.onDelete)) }
        }
    },
    isWide = true,
) { modifier ->
    val fill = filled.fill
    val shares = sharesOf(filled)
    val most = shares.maxOfOrNull { it.size ?: 0 } ?: 0
    val list = rememberLazyListState()
    val boxes = boxesOf(filled.chosen.isNotEmpty())
    LaunchedEffect(filled.open) {
        val at = shares.indexOfFirst { it.line != null && it.line == filled.open }
        // The head and the free part come first
        if (at >= 0) list.showFrom(at + 1 + if (fill.isDone) 1 else 0)
    }
    LazyColumn(modifier, list) {
        item(HEAD) { FillHead(filled, shares, actions.onStorage) }
        if (fill.isDone) freeing(filled, actions, boxes)
        shares.forEach { share ->
            val line = share.line
            val isOpen = line != null && line == filled.open
            item(share.name) {
                val onPress = if (line == null) actions.onBin.takeIf { share.isBin } else ({ actions.onTurn(line) })
                ShareRow(share, most, isOpen, onPress, Modifier.animateItem(placementSpec = Motion.open()))
            }
            when {
                !isOpen -> Unit
                line == FillLine.Apps -> apps(filled, actions)
                else -> files(filled, actions, boxes)
            }
        }
        if (!fill.isDone) item(COUNTING) { Quiet(pluralStringResource(R.plurals.counting, fill.files, fill.files)) }
    }
}

/** What opens low on the page comes up, or its files would be under the edge. */
private suspend fun LazyListState.showFrom(at: Int) {
    val line = layoutInfo.visibleItemsInfo.find { it.index == at }
    val half = (layoutInfo.viewportStartOffset + layoutInfo.viewportEndOffset) / 2
    if (line == null || line.offset < 0 || line.offset > half) animateScrollToItem(at)
}

internal fun LazyListScope.files(
    filled: Filled,
    actions: FillActions,
    boxes: State<Float>,
) {
    items(filled.items, key = { it.file.path }) {
        FileRow(it, it.file in filled.chosen, actions, boxes, filled.chosen.isNotEmpty(), Modifier.animateItem())
    }
    if (filled.items.size >= Fill.MOST && filled.open is FillLine.Of) {
        item(MOST) { Quiet(stringResource(R.string.only_biggest)) }
    }
}

private const val HEAD = "head"
private const val COUNTING = "counting"
private const val MOST = "most"
