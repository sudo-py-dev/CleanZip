package com.cleanzip.app.folders

import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import com.cleanzip.app.R
import com.cleanzip.app.desk.DeskState
import com.cleanzip.app.files.Item
import com.cleanzip.app.files.Kind
import com.cleanzip.app.inside.Node
import com.cleanzip.app.ui.Centered
import com.cleanzip.app.ui.LateLoading
import com.cleanzip.app.ui.Message
import com.cleanzip.app.ui.Page
import com.cleanzip.app.ui.ThingRow
import com.cleanzip.app.ui.sizeText
import com.cleanzip.app.ui.theme.Corner
import com.cleanzip.app.ui.theme.Motion
import com.cleanzip.app.ui.theme.Space
import kotlinx.coroutines.withTimeoutOrNull

/** What a person can press here. */
class FoldersActions(
    val onItem: (Item) -> Unit = {},
    val onChoose: (Node) -> Unit = {},
    val onInside: (Node) -> Unit = {},
    val onExtract: () -> Unit = {},
    val onOtherPlace: () -> Unit = {},
    val onStop: () -> Unit = {},
    val onFresh: () -> Unit = {},
    /** Null at the top, where nothing is above. */
    val onUp: (() -> Unit)? = null,
)

/** The way to the open folder, as people call it. [name] is its last part. */
class Way(
    val name: String,
    val path: String,
)

@Composable
fun FoldersScreen(
    way: Way,
    state: DeskState,
    actions: FoldersActions,
) = Page(way.name, onBack = actions.onUp, bottom = bottomFor(state, actions)) { modifier ->
    Column(modifier) {
        Text(
            way.path,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            overflow = TextOverflow.StartEllipsis,
            maxLines = 1,
            style = MaterialTheme.typography.bodyMedium,
        )
        val items = state.items
        when {
            items == null -> Centered(Modifier.weight(1f)) { LateLoading(stringResource(R.string.reading)) }
            items.isEmpty() -> Message(R.drawable.ic_folder, stringResource(R.string.empty_folder), Modifier.weight(1f))
            else -> Items(inOrder(items, state), state, actions, Modifier.weight(1f))
        }
    }
}

/** What was just made stands right above its archive, where the eye still is. */
internal fun inOrder(
    items: List<Item>,
    state: DeskState,
): List<Item> {
    val fresh = state.fresh ?: return items
    val made = items.find { it.file == fresh.folder } ?: return items
    val others = items - made
    val at = others.indexOfFirst { it.file == fresh.archive }
    return if (at < 0) items else others.take(at) + made + others.drop(at)
}

@Composable
private fun Items(
    items: List<Item>,
    state: DeskState,
    actions: FoldersActions,
    modifier: Modifier,
) {
    val list = rememberLazyListState()
    val opened = state.opened
    // The photos come a moment later, and then it grows once more
    LaunchedEffect(opened?.item, opened?.inside != null, opened?.pictures.isNullOrEmpty()) {
        if (opened?.inside == null) return@LaunchedEffect
        // After a turn of the phone it can be far below
        val isInSight = list.layoutInfo.visibleItemsInfo.any { it.key == opened.item.path }
        if (!isInSight) list.scrollToItem(items.indexOfFirst { it.file == opened.item }.coerceAtLeast(0))
        list.follow(opened.item.path)
    }
    LazyColumn(modifier, list, contentPadding = PaddingValues(vertical = Space.s)) {
        items(items, key = { it.file.path }, contentType = { it.kind == Kind.ARCHIVE }) { item ->
            if (item.kind == Kind.ARCHIVE) {
                ArchiveRow(
                    item,
                    state.opened?.takeIf {
                        it.item == item.file
                    },
                    actions,
                    Modifier.animateItem(placementSpec = Motion.open()),
                )
            } else {
                ItemRow(item, isFresh = item.file == state.fresh?.folder, {
                    actions.onItem(item)
                }, Modifier.animateItem(placementSpec = Motion.open()))
            }
        }
    }
}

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

@Composable
private fun ItemRow(
    item: Item,
    isFresh: Boolean,
    onClick: () -> Unit,
    modifier: Modifier,
) = FreshOr(isFresh, modifier) { ink ->
    val name =
        when (item.kind) {
            Kind.PHONE -> stringResource(R.string.phone)
            Kind.CARD -> stringResource(R.string.memory_card)
            else -> item.file.name
        }
    val shape = RoundedCornerShape(Corner.card)
    ThingRow(item.kind.icon, name, factOf(item), Modifier.clip(shape).clickable(onClick = onClick), ink)
}

@Composable
internal fun factOf(item: Item): String? {
    val amount = item.amount ?: return null
    if (!item.isFolder) return sizeText(amount)
    return pluralStringResource(R.plurals.items, amount.toInt(), amount.toInt())
}
