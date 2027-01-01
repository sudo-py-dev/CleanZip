package com.cleanfolder.app.fill

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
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
import com.cleanfolder.app.R
import com.cleanfolder.app.desk.FillLine
import com.cleanfolder.app.desk.Filled
import com.cleanfolder.app.desk.Notice
import com.cleanfolder.app.desk.NoticeLine
import com.cleanfolder.app.files.Fill
import com.cleanfolder.app.files.Item
import com.cleanfolder.app.ui.ButtonJob
import com.cleanfolder.app.ui.Buttons
import com.cleanfolder.app.ui.ComesUp
import com.cleanfolder.app.ui.Hint
import com.cleanfolder.app.ui.IconAction
import com.cleanfolder.app.ui.Page
import com.cleanfolder.app.ui.Part
import com.cleanfolder.app.ui.PressRow
import com.cleanfolder.app.ui.WorkButton
import com.cleanfolder.app.ui.boxesOf
import com.cleanfolder.app.ui.sizeText
import com.cleanfolder.app.ui.theme.Motion
import com.cleanfolder.app.ui.theme.Space
import java.io.File

class FillActions(
    val onTurn: (FillLine) -> Unit = {},
    val onTick: (File) -> Unit = {},
    val onTickAll: () -> Unit = {},
    /** A touch on a file, to look at it before it goes. */
    val onLook: (Item) -> Unit = {},
    val onStorage: (File) -> Unit = {},
    val onDelete: () -> Unit = {},
    val onAgain: () -> Unit = {},
    /** Null: this Android has no way to clear the cache of all apps. */
    val onCache: (() -> Unit)? = null,
    val onEmptyBin: () -> Unit = {},
    val forApps: AppActions = AppActions(),
    val onBack: () -> Unit = {},
)

/** First what can go, and below it what fills the phone. A line opens in its place, and nothing goes by itself. */
@Composable
fun CleanScreen(
    filled: Filled,
    notice: Notice?,
    actions: FillActions,
) = Page(
    stringResource(R.string.clean_phone),
    onBack = actions.onBack,
    end = { IconAction(R.drawable.ic_refresh, stringResource(R.string.refresh), onClick = actions.onAgain) },
    foot = { FillFoot(filled, notice, actions.onDelete) },
) { modifier ->
    val list = rememberLazyListState()
    val boxes = boxesOf(filled.chosen.isNotEmpty())
    val open = filled.open
    val lines = linesOf(filled, actions)
    val shares = sharesOf(filled)
    val kinds = shares.filterNot { it.isBin }
    LaunchedEffect(open) {
        if (open == null) return@LaunchedEffect
        val can = lines.indexOfFirst { it.line == open }
        val kind = kinds.indexOfFirst { it.line == open }
        if (can >= 0) list.showFrom(can + 2)
        if (kind >= 0) list.showFrom(kind + 2 + if (lines.isEmpty()) 0 else lines.size + 1)
    }
    LazyColumn(modifier, list) {
        item("head") { FillHead(filled, shares, actions.onStorage) }
        if (lines.isNotEmpty()) item("can go") { Part(stringResource(R.string.can_go)) }
        lines.forEach { line ->
            item("can ${line.key}") { CanRow(line, line.line != null && line.line == open, Modifier.animateItem()) }
            if (line.line != null && line.line == open) behind(line.line, filled, actions, boxes)
        }
        item("fills") { Part(stringResource(R.string.fill)) }
        kinds.forEach { share ->
            val isOpen = share.line != null && share.line == open
            val onPress = share.line?.let { { actions.onTurn(it) } }
            item("kind ${share.name}") {
                ShareRow(share, isOpen, onPress, Modifier.animateItem(placementSpec = Motion.open()))
            }
            if (isOpen && share.line == FillLine.Apps) apps(filled.apps, actions.forApps)
            if (isOpen && share.line != FillLine.Apps) files(filled, actions, boxes)
        }
        if (!filled.fill.isDone) {
            item("counting") { Hint(pluralStringResource(R.plurals.counting, filled.fill.files, filled.fill.files)) }
        }
        item("end") { Spacer(Modifier.height(Space.l)) }
    }
}

private fun LazyListScope.behind(
    line: FillLine,
    filled: Filled,
    actions: FillActions,
    boxes: State<Float>,
) {
    if (line == FillLine.Doubles) return doubles(filled, actions, boxes)
    if ((line as? FillLine.Can)?.spare?.isSafe == true) {
        item("tick all") {
            val title = stringResource(R.string.tick_all)
            PressRow(R.drawable.ic_select_all, title, Modifier.animateItem(), control = {}, onClick = actions.onTickAll)
        }
    }
    files(filled, actions, boxes)
}

/** What was told, and the button for what is ticked. */
@Composable
private fun ColumnScope.FillFoot(
    filled: Filled,
    notice: Notice?,
    onDelete: () -> Unit,
) {
    if (notice != null) Buttons { NoticeLine(notice) }
    ComesUp(filled.ticked.ifEmpty { null }) { ticked ->
        val size = ticked.sumOf { it.amount ?: 0 }
        val text =
            if (size > 0) {
                stringResource(R.string.delete_size, ticked.size, sizeText(size))
            } else {
                stringResource(R.string.delete_count, ticked.size)
            }
        Buttons { WorkButton(ButtonJob(text, R.drawable.ic_delete, onPress = onDelete)) }
    }
}

/** What opens low on the page comes up, or its files would be under the edge. */
private suspend fun LazyListState.showFrom(at: Int) {
    val line = layoutInfo.visibleItemsInfo.find { it.index == at }
    val half = (layoutInfo.viewportStartOffset + layoutInfo.viewportEndOffset) / 2
    if (line == null || line.offset < 0 || line.offset > half) animateScrollToItem(at)
}

private fun LazyListScope.files(
    filled: Filled,
    actions: FillActions,
    boxes: State<Float>,
) {
    items(filled.items, key = { it.file.path }) {
        FileRow(it, it.file in filled.chosen, actions, boxes, filled.chosen.isNotEmpty(), Modifier.animateItem())
    }
    if (filled.items.size >= Fill.MOST && filled.open is FillLine.Of) {
        item("most") { Hint(stringResource(R.string.only_biggest)) }
    }
}
