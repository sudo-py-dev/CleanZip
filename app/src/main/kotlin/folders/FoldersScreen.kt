package com.cleanzip.app.folders

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.cleanzip.app.R
import com.cleanzip.app.desk.DeskState
import com.cleanzip.app.desk.Job
import com.cleanzip.app.desk.isCarrying
import com.cleanzip.app.files.Item
import com.cleanzip.app.inside.Node
import com.cleanzip.app.live.Live
import com.cleanzip.app.live.LocalLive
import com.cleanzip.app.ui.Centered
import com.cleanzip.app.ui.IconAction
import com.cleanzip.app.ui.LateLoading
import com.cleanzip.app.ui.Message
import com.cleanzip.app.ui.Page
import com.cleanzip.app.ui.short

/** What a person can press here. */
class FoldersActions(
    val onItem: (Item) -> Unit = {},
    val onChoose: (Node) -> Unit = {},
    val onInside: (Node) -> Unit = {},
    /** A file, with the app that the person chooses now. */
    val onOpenWith: (Item) -> Unit = {},
    /** The same for a file in the open archive. The second is true when the person wants to choose. */
    val onView: (Node, Boolean) -> Unit = { _, _ -> },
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
    /** The menu on the side. */
    val onSide: () -> Unit = {},
    val more: MoreActions = MoreActions(),
    /** Null at the top, where nothing is above. */
    val onUp: (() -> Unit)? = null,
)

/** The way to the open folder, as people call it. [name] is its last part, and [above] is the way without it. */
class Way(
    val name: String,
    val path: String,
    val storage: String? = null,
    val above: String? = null,
)

@Composable
fun FoldersScreen(
    way: Way,
    state: DeskState,
    actions: FoldersActions,
    usable: Usable = Usable(),
    live: Live = remember { Live() },
) = CompositionLocalProvider(LocalLive provides live) {
    Page(
        titleOf(state),
        // Who chooses files for an archive has one thing to do
        start = {
            IconAction(
                R.drawable.ic_close,
                stringResource(R.string.leave_choosing),
                onClick = actions.onLeavePicking,
            )
        },
        bar = if (state.adding == null) ({ FilesBar(titleOf(state), live, state, actions, usable) }) else null,
        foot = { Foot(way.path, state, actions, live) },
        isWide = true,
    ) { modifier ->
        val items = state.items
        if (!items.isNullOrEmpty()) return@Page Items(inOrder(items, state), way, state, actions, modifier)
        Column(modifier) {
            if (state.folder != null) UpRow(way, state, actions)
            val rest = Modifier.weight(1f)
            if (items == null) {
                Centered(rest) { LateLoading(stringResource(R.string.reading)) }
            } else {
                Message(R.drawable.ic_folder, stringResource(R.string.empty_folder), rest)
            }
        }
    }
}

@Composable
private fun titleOf(state: DeskState): String {
    val count = state.ticked
    return when {
        state.isCarrying && state.opened == null -> stringResource(R.string.where_to)
        count > 0 -> pluralStringResource(R.plurals.are_chosen, count, count)
        state.isChoosing -> stringResource(R.string.choose_files)
        else -> state.opened?.let { short(it.item.name) } ?: stringResource(R.string.app_name)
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
