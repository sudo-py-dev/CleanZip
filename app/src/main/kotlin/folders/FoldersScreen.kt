package com.cleanzip.app.folders

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import com.cleanzip.app.R
import com.cleanzip.app.desk.DeskState
import com.cleanzip.app.desk.Job
import com.cleanzip.app.files.Item
import com.cleanzip.app.inside.Node
import com.cleanzip.app.ui.BIG_TEXT
import com.cleanzip.app.ui.Centered
import com.cleanzip.app.ui.IconAction
import com.cleanzip.app.ui.LateLoading
import com.cleanzip.app.ui.Message
import com.cleanzip.app.ui.Page
import com.cleanzip.app.ui.QuietButton
import com.cleanzip.app.ui.atEdge

/** What a person can press here. */
class FoldersActions(
    val onItem: (Item) -> Unit = {},
    val onChoose: (Node) -> Unit = {},
    val onInside: (Node) -> Unit = {},
    val onExtract: () -> Unit = {},
    val onOtherPlace: () -> Unit = {},
    val onStop: () -> Unit = {},
    val onFresh: () -> Unit = {},
    /** Begins to choose what is compressed, and ends it. */
    val onPicking: () -> Unit = {},
    val onPick: (Item) -> Unit = {},
    val onPickAll: () -> Unit = {},
    val onCompress: () -> Unit = {},
    /** What was chosen goes into the archive that was open. */
    val onAdd: () -> Unit = {},
    val onJobs: () -> Unit = {},
    val onSearch: () -> Unit = {},
    val onMore: () -> Unit = {},
    val onStopJob: (Job) -> Unit = {},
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
) = Page(
    if (state.picked == null) way.name else stringResource(R.string.choose_files),
    onBack = actions.onUp,
    end = { TopEnd(state, actions) },
    bottom = { Bottom(state, actions) },
) { modifier ->
    Column(modifier) {
        PathLine(way, state, actions)
        val items = state.items
        when {
            items == null -> Centered(Modifier.weight(1f)) { LateLoading(stringResource(R.string.reading)) }
            items.isEmpty() -> Message(R.drawable.ic_folder, stringResource(R.string.empty_folder), Modifier.weight(1f))
            else -> Items(inOrder(items, state), state, actions, Modifier.weight(1f))
        }
    }
}

/** With big text two icons leave no place for the title. Then the search is one line lower. */
private val searchIsLower @Composable get() = LocalDensity.current.fontScale >= BIG_TEXT

/** The way out of choosing. Otherwise the search, and everything that is needed less often. */
@Composable
private fun TopEnd(
    state: DeskState,
    actions: FoldersActions,
) {
    val last = Modifier.atEdge(end = true)
    if (state.picked != null) {
        IconAction(R.drawable.ic_close, stringResource(R.string.leave_choosing), last, actions.onPicking)
        return
    }
    if (!searchIsLower) SearchIcon(actions.onSearch)
    IconAction(R.drawable.ic_more, stringResource(R.string.more), last, actions.onMore)
}

@Composable
private fun PathLine(
    way: Way,
    state: DeskState,
    actions: FoldersActions,
) = Row(verticalAlignment = Alignment.CenterVertically) {
    Text(
        way.path,
        Modifier.weight(1f),
        MaterialTheme.colorScheme.onSurfaceVariant,
        overflow = TextOverflow.StartEllipsis,
        maxLines = 1,
        style = MaterialTheme.typography.bodyMedium,
    )
    if (state.picked != null) {
        QuietButton(stringResource(R.string.choose_all), actions.onPickAll, icon = R.drawable.ic_checklist)
    } else if (searchIsLower) {
        SearchIcon(actions.onSearch, Modifier.atEdge(end = true))
    }
}

@Composable
internal fun SearchIcon(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) = IconAction(R.drawable.ic_search, stringResource(R.string.search), modifier, onClick)

/** What was just made stands right above its archive, where the eye still is. */
internal fun inOrder(
    items: List<Item>,
    state: DeskState,
): List<Item> {
    val fresh = state.fresh ?: return items
    val made = items.find { it.file == fresh.first } ?: return items
    val others = items - made
    val at = others.indexOfFirst { it.file == fresh.beside }
    return if (at < 0) items else others.take(at) + made + others.drop(at)
}
