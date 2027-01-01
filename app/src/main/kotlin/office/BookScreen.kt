package com.cleanfolder.app.office

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import com.cleanfolder.app.R
import com.cleanfolder.app.desk.Notice
import com.cleanfolder.app.desk.Study
import com.cleanfolder.app.settings.TextLook
import com.cleanfolder.app.ui.theme.Size
import com.cleanfolder.app.ui.theme.Space
import com.cleanfolder.app.write.findAll
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
internal fun BookScreen(
    study: Study,
    book: Book,
    look: TextLook,
    notice: Notice?,
    actions: OfficeActions,
) {
    var at by rememberSaveable { mutableIntStateOf(study.start) } // why: Compose keeps it over a turn of the phone
    LaunchedEffect(at) { actions.onPlace(at) }
    val searching = rememberSearching()
    val hits = rememberHits(book, searching.word, book::find)
    val now = hits?.getOrNull(searching.at)
    LaunchedEffect(now) { now?.let { at = it.sheet } }
    val ink = remember(look.hasDarkPaper) { PaperInk(look.hasDarkPaper) }
    val grid = book.sheets.getOrNull(at) ?: return
    OfficeFrame(study, look, notice, actions, searching, hits?.size, { GridPress(grid) }, foot = {
        if (grid.isCut) Box(Modifier.padding(Space.l, Space.m)) { Remark(R.string.is_cut, PaperInk(false)) }
        if (book.sheets.size > 1) Sheets(book, at) { at = it }
    }) {
        // Each sheet stays where the person left it
        rememberSaveableStateHolder().SaveableStateProvider(at) {
            // A big sheet takes a moment to be measured
            val sizes by produceState<GridSizes?>(null, grid) {
                value = withContext(Dispatchers.Default) { GridSizes(grid) }
            }
            Box(Modifier.fillMaxSize().background(Color(ink.paper))) {
                sizes?.let { all ->
                    val here = remember(hits, at) { hits.orEmpty().filterTo(HashSet()) { it.sheet == at } }
                    GridPage(all, ink, here, now?.takeIf { it.sheet == at }, actions.onCopy)
                }
            }
        }
    }
}

@Composable
private fun Sheets(
    book: Book,
    at: Int,
    onSheet: (Int) -> Unit,
) {
    val list = rememberLazyListState(at)
    LaunchedEffect(at) {
        val seen = list.layoutInfo.visibleItemsInfo.map { it.index }
        // The last one that is seen may be cut
        if (at !in seen.dropLast(1)) list.animateScrollToItem(at)
    }
    LazyRow(Modifier.fillMaxWidth(), list, PaddingValues(horizontal = Space.s)) {
        itemsIndexed(book.sheets) { index, sheet -> Sheet(sheet.name, index == at) { onSheet(index) } }
    }
}

@Composable
private fun Sheet(
    name: String,
    isOpen: Boolean,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val line = if (isOpen) colors.secondary else Color.Transparent
    Box(
        Modifier
            .height(Size.touchMin)
            .selectable(isOpen, role = Role.Tab, onClick = onClick)
            .padding(horizontal = Space.m)
            .drawBehind {
                val high = Space.hair.toPx()
                drawRect(line, Offset(0f, size.height - high), size.copy(height = high))
            },
        Alignment.Center,
    ) {
        Text(
            name,
            Modifier.widthIn(max = Size.menu),
            color = if (isOpen) colors.secondary else colors.onSurfaceVariant,
            overflow = TextOverflow.MiddleEllipsis,
            maxLines = 1,
            style = MaterialTheme.typography.labelLarge,
        )
    }
}

/** From the first sheet to the last, line after line. */
internal fun Book.find(word: String): List<GridHit> =
    sheets
        .asSequence()
        .flatMapIndexed { at, grid ->
            (0 until grid.rows).asSequence().flatMap { row ->
                grid
                    .line(row)
                    ?.all
                    .orEmpty()
                    .filter { (_, cell) -> findAll(cell.text, word).isNotEmpty() }
                    .map { (column, _) -> GridHit(at, row, column) }
            }
        }.take(MOST)
        .toList()

private const val MOST = 1_000
