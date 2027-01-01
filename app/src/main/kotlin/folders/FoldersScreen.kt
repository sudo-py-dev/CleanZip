package com.cleanfolder.app.folders

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.cleanfolder.app.R
import com.cleanfolder.app.desk.DeskState
import com.cleanfolder.app.desk.Job
import com.cleanfolder.app.desk.isCarrying
import com.cleanfolder.app.files.Item
import com.cleanfolder.app.home.icon
import com.cleanfolder.app.inside.Node
import com.cleanfolder.app.ui.Centered
import com.cleanfolder.app.ui.LateLoading
import com.cleanfolder.app.ui.Message
import com.cleanfolder.app.ui.Page
import com.cleanfolder.app.ui.short

/** What a person can press here. */
class FoldersActions(
    val onItem: (Item) -> Unit = {},
    val onChoose: (Node) -> Unit = {},
    val onInside: (Node) -> Unit = {},
    /** A file in the open archive is opened. */
    val onView: (Node) -> Unit = {},
    /** The three at the top. */
    val onAdd: () -> Unit = {},
    val onExtract: () -> Unit = {},
    val onDelete: () -> Unit = {},
    /** Into the tray. True: they leave their old place. */
    val onTake: (Boolean) -> Unit = {},
    val tray: TrayActions = TrayActions(),
    val onFresh: () -> Unit = {},
    val onPick: (Item) -> Unit = {},
    val onPickAll: () -> Unit = {},
    val onLeavePicking: () -> Unit = {},
    /** What was chosen goes into the archive that was open. */
    val onPut: () -> Unit = {},
    val onStopJob: (Job) -> Unit = {},
    val more: MoreActions = MoreActions(),
    val onBack: () -> Unit = {},
)

/** The way to the open folder, as people call it. [name] is its last part, and [above] is the way without it. */
class Way(
    val name: String,
    val path: String,
    val above: String? = null,
)

@Composable
fun FoldersScreen(
    way: Way,
    state: DeskState,
    actions: FoldersActions,
    usable: Usable = Usable(),
    /** Where the person is in the list. */
    list: LazyListState = rememberLazyListState(),
) {
    val title = titleOf(state, short(way.name))
    Page(
        title,
        bar = { FilesBar(title, state, actions, usable, actions.onBack, actions.onPickAll) },
        foot = { Foot(state, actions) },
        isWide = true,
    ) { modifier ->
        val items = state.items
        if (!items.isNullOrEmpty()) return@Page Items(inOrder(items, state), state, actions, list, modifier)
        if (items == null) {
            Centered(modifier) { LateLoading(stringResource(R.string.reading)) }
        } else {
            val text = if (state.group == null) R.string.empty_folder else R.string.nothing_here
            Message(state.group?.icon ?: R.drawable.ic_folder, stringResource(text), modifier)
        }
    }
}

@Composable
private fun titleOf(
    state: DeskState,
    place: String,
): String {
    val count = state.ticked
    return when {
        state.isCarrying -> stringResource(R.string.where_to)
        count > 0 -> pluralStringResource(R.plurals.are_chosen, count, count)
        state.isChoosing -> stringResource(R.string.choose_files)
        else -> place
    }
}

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
