package com.cleanzip.app.inside

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.cleanzip.app.R
import com.cleanzip.app.desk.DeskState
import com.cleanzip.app.desk.Opened
import com.cleanzip.app.files.Wanted
import com.cleanzip.app.folders.FilesBar
import com.cleanzip.app.folders.FoldersActions
import com.cleanzip.app.folders.Foot
import com.cleanzip.app.folders.Usable
import com.cleanzip.app.folders.Way
import com.cleanzip.app.live.Live
import com.cleanzip.app.live.LocalLive
import com.cleanzip.app.ui.Message
import com.cleanzip.app.ui.Page
import com.cleanzip.app.ui.SearchField
import com.cleanzip.app.ui.lineBelow
import com.cleanzip.app.ui.short
import com.cleanzip.app.ui.theme.Space
import com.cleanzip.app.ui.wayText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** An archive looks like a folder of the phone. Only its first page has a head, with how big it is and becomes. */
@Composable
fun InsideScreen(
    node: Node,
    state: DeskState,
    /** Where the archive is. */
    way: Way,
    actions: FoldersActions,
    usable: Usable = Usable(),
    live: Live = remember { Live() },
    onBack: () -> Unit,
) {
    val opened = state.opened ?: return
    val inside = opened.inside ?: return
    var text by rememberSaveable { mutableStateOf<String?>(null) } // why: what is written stays over a turn
    val leave = { text = null }
    BackHandler(text != null, leave)
    CompositionLocalProvider(LocalLive provides live) {
        Page(
            titleOf(node, opened, isSearching = text != null),
            bar = {
                val title = titleOf(node, opened, isSearching = text != null)
                FilesBar(title, live, state, actions, usable, { text = "" }, if (text != null) leave else onBack)
            },
            foot = { Foot(placeOf(way, opened, node, state.isGuest), state, actions, live) },
            isWide = true,
        ) { modifier ->
            Column(modifier) {
                val written = text
                if (written != null) {
                    Box(Modifier.lineBelow().padding(Space.l, Space.s)) { SearchField(written) { text = it } }
                    InsideResults(inside.root, written, opened, actions, leave, Modifier.weight(1f))
                    return@Column
                }
                if (node.children.isEmpty()) {
                    Message(R.drawable.ic_folder, stringResource(R.string.empty_folder), Modifier.weight(1f))
                } else {
                    // It stays out of the list, or the bar would grow again each time it comes back into sight
                    val growth = growthOf(inside, opened.chosen)
                    val head = @Composable { ArchiveHead(opened, inside, state.space, growth::value) }
                    Nodes(
                        node.children,
                        opened,
                        actions,
                        Modifier.weight(1f),
                        head.takeIf {
                            node.path ==
                                inside.start.path
                        },
                    )
                }
            }
        }
    }
}

/** The archive, until something in it is chosen. */
@Composable
private fun titleOf(
    node: Node,
    opened: Opened,
    isSearching: Boolean,
): String {
    val count = opened.chosen.size
    return when {
        count > 0 -> pluralStringResource(R.plurals.are_chosen, count, count)
        isSearching -> stringResource(R.string.search)
        // Its first page is the archive, also when all of it is in one folder
        node.path ==
            opened.inside
                ?.start
                ?.path -> short(opened.item.name)
        else -> short(node.name)
    }
}

private fun placeOf(
    way: Way,
    opened: Opened,
    node: Node,
    isGuest: Boolean,
): String {
    if (node.path == opened.inside?.start?.path) {
        // The place of a lent archive is only a sentence
        return if (isGuest) way.path else way.path + wayText(listOf(opened.item.name))
    }
    val steps = listOf(opened.item.name) + node.path.split('/').filter { it.isNotEmpty() }
    return way.path + wayText(steps)
}

@Composable
private fun Nodes(
    nodes: List<Node>,
    opened: Opened,
    actions: FoldersActions,
    modifier: Modifier,
    head: (@Composable () -> Unit)? = null,
    placeOf: (Node) -> String? = { null },
    onOpen: (Node) -> Unit = actions.onInside,
) = LazyColumn(modifier) {
    if (head != null) item(HEAD) { head() }
    // Two files can have one name, so the number is a part of the key
    itemsIndexed(nodes, key = { at, node -> "$at ${node.path}" }) { _, node ->
        NodeRow(
            node,
            opened,
            { actions.onChoose(node) },
            { onOpen(node) },
            { actions.onView(node) },
            place = placeOf(node),
        )
    }
}

private const val HEAD = "head"

/** From the whole archive, whatever folder is open. Files that are chosen here stay chosen. */
@Composable
private fun InsideResults(
    root: Node,
    text: String,
    opened: Opened,
    actions: FoldersActions,
    onLeave: () -> Unit,
    modifier: Modifier,
) {
    val found by produceState<List<Node>?>(null, root, text) {
        val wanted = Wanted(text)
        value = if (wanted.isEmpty) null else withContext(Dispatchers.Default) { Tree.search(root, wanted).toList() }
    }
    val nodes = found
    when {
        nodes == null -> Message(R.drawable.ic_search, stringResource(R.string.search_about), modifier)
        nodes.isEmpty() -> Message(R.drawable.ic_search, stringResource(R.string.nothing_found), modifier)
        else ->
            Nodes(nodes, opened, actions, modifier, placeOf = { it.path.substringBeforeLast('/', "") }) {
                onLeave()
                actions.onInside(it)
            }
    }
}
