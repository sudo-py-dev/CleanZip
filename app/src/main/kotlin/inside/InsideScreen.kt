package com.cleanzip.app.inside

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.cleanzip.app.R
import com.cleanzip.app.desk.Opened
import com.cleanzip.app.files.Wanted
import com.cleanzip.app.folders.FoldersActions
import com.cleanzip.app.folders.SearchIcon
import com.cleanzip.app.folders.extractJob
import com.cleanzip.app.folders.howMuch
import com.cleanzip.app.ui.IconAction
import com.cleanzip.app.ui.Message
import com.cleanzip.app.ui.Page
import com.cleanzip.app.ui.PlaceOf
import com.cleanzip.app.ui.SearchField
import com.cleanzip.app.ui.WorkButton
import com.cleanzip.app.ui.atEdge
import com.cleanzip.app.ui.theme.Space
import com.cleanzip.app.ui.together
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** The whole archive, one folder after the other. */
@Composable
fun InsideScreen(
    node: Node,
    opened: Opened,
    actions: FoldersActions,
    onBack: () -> Unit,
) {
    val inside = opened.inside ?: return
    var text by rememberSaveable { mutableStateOf<String?>(null) } // why: what is written stays over a turn
    val leave = { text = null }
    BackHandler(text != null, leave)
    Page(
        if (text != null) stringResource(R.string.search) else node.name.ifEmpty { opened.item.name },
        onBack = if (text != null) leave else onBack,
        end = {
            if (text == null) SearchIcon({ text = "" })
            IconAction(R.drawable.ic_more, stringResource(R.string.more), Modifier.atEdge(end = true), actions.onMore)
        },
        bottom = {
            Text(
                howMuch(inside, opened),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
            )
            WorkButton(extractJob(opened, actions))
        },
    ) { modifier ->
        Column(modifier) {
            val written = text
            if (written != null) {
                SearchField(written) { text = it }
                InsideResults(inside.root, written, opened, actions, leave, Modifier.weight(1f))
                return@Column
            }
            if (node.path.isNotEmpty()) PlaceOf(placeOf(opened, node.path), MaterialTheme.typography.bodyMedium)
            if (node.children.isEmpty()) {
                Message(R.drawable.ic_folder, stringResource(R.string.empty_folder), Modifier.weight(1f))
            } else {
                Nodes(node.children, opened, actions, Modifier.weight(1f))
            }
        }
    }
}

private fun placeOf(
    opened: Opened,
    path: String,
) = together("${opened.item.name} \u203A ${path.replace("/", " \u203A ")}")

@Composable
private fun Nodes(
    nodes: List<Node>,
    opened: Opened,
    actions: FoldersActions,
    modifier: Modifier,
    placeOf: (Node) -> String? = { null },
    onOpen: (Node) -> Unit = actions.onInside,
) = LazyColumn(modifier, contentPadding = PaddingValues(vertical = Space.s)) {
    // Two files can have one name, so the number is a part of the key
    itemsIndexed(nodes, key = { at, node -> "$at ${node.path}" }) { _, node ->
        NodeRow(node, opened, { actions.onChoose(node) }, { onOpen(node) }, place = placeOf(node))
    }
}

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
            Nodes(nodes, opened, actions, modifier, { it.path.substringBeforeLast('/', "").replace("/", " \u203A ") }) {
                onLeave()
                actions.onInside(it)
            }
    }
}
