package com.cleanfolder.app.inside

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.cleanfolder.app.R
import com.cleanfolder.app.desk.DeskState
import com.cleanfolder.app.desk.Opened
import com.cleanfolder.app.files.Wanted
import com.cleanfolder.app.folders.FilesBar
import com.cleanfolder.app.folders.FoldersActions
import com.cleanfolder.app.folders.Foot
import com.cleanfolder.app.folders.Usable
import com.cleanfolder.app.ui.ChosenPart
import com.cleanfolder.app.ui.LocalWanted
import com.cleanfolder.app.ui.Message
import com.cleanfolder.app.ui.Page
import com.cleanfolder.app.ui.SearchBar
import com.cleanfolder.app.ui.roomBelow
import com.cleanfolder.app.ui.short
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** An archive looks like a folder of the phone. Only its first page has a head, with how big it is and becomes. */
@Composable
fun InsideScreen(
    node: Node,
    state: DeskState,
    actions: FoldersActions,
    usable: Usable = Usable(),
    onBack: () -> Unit,
) {
    val opened = state.opened ?: return
    val inside = opened.inside ?: return
    var text by rememberSaveable { mutableStateOf<String?>(null) } // why: what is written stays over a turn
    val leave = { text = null }
    BackHandler(text != null, leave)
    val title = titleOf(node, opened)
    Page(
        title,
        bar = {
            val written = text
            if (written != null) {
                SearchBar(written, stringResource(R.string.search_in, short(opened.item.name)), { text = it }, leave)
            } else {
                FilesBar(title, state, actions, usable, onBack, { actions.onChoose(node) }) { text = "" }
            }
        },
        foot = { Foot(state, actions) },
        isWide = true,
    ) { modifier ->
        Column(modifier) {
            val written = text
            if (written != null) {
                ChosenPart(opened.chosen.size, actions.onLeavePicking)
                InsideResults(inside.root, node.children, written, opened, actions, leave, Modifier.weight(1f))
                return@Column
            }
            if (node.children.isEmpty()) {
                Message(R.drawable.ic_folder, stringResource(R.string.empty_folder), Modifier.weight(1f))
            } else {
                val head = @Composable { ArchiveHead(opened, inside, state.space) }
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

/** The archive, until something in it is chosen. */
@Composable
private fun titleOf(
    node: Node,
    opened: Opened,
): String {
    val count = opened.chosen.size
    return when {
        count > 0 -> pluralStringResource(R.plurals.are_chosen, count, count)
        // Its first page is the archive, also when all of it is in one folder
        node.path ==
            opened.inside
                ?.start
                ?.path -> short(opened.item.name)
        else -> short(node.name)
    }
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
) = LazyColumn(modifier, contentPadding = roomBelow()) {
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
    /** What is in the open folder, until something is written. */
    before: List<Node>,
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
    val open = { node: Node ->
        onLeave()
        actions.onInside(node)
    }
    when {
        nodes == null -> Nodes(before, opened, actions, modifier, onOpen = open)
        nodes.isEmpty() -> Message(R.drawable.ic_search, stringResource(R.string.nothing_found), modifier)
        else ->
            CompositionLocalProvider(LocalWanted provides Wanted(text)) {
                Nodes(
                    nodes,
                    opened,
                    actions,
                    modifier,
                    placeOf = { it.path.substringBeforeLast('/', "") },
                    onOpen = open,
                )
            }
    }
}
