package com.cleanzip.app.inside

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import com.cleanzip.app.R
import com.cleanzip.app.desk.Opened
import com.cleanzip.app.folders.FoldersActions
import com.cleanzip.app.folders.extractJob
import com.cleanzip.app.folders.howMuch
import com.cleanzip.app.ui.Message
import com.cleanzip.app.ui.Page
import com.cleanzip.app.ui.WorkButton
import com.cleanzip.app.ui.theme.Space
import com.cleanzip.app.ui.together

/** The whole archive, one folder after the other. */
@Composable
fun InsideScreen(
    node: Node,
    opened: Opened,
    actions: FoldersActions,
    onBack: () -> Unit,
) {
    val inside = opened.inside ?: return
    val quiet = MaterialTheme.colorScheme.onSurfaceVariant
    val archive = opened.item.name
    Page(
        node.name.ifEmpty { archive },
        onBack = onBack,
        bottom = {
            Text(howMuch(inside, opened), color = quiet, style = MaterialTheme.typography.bodyMedium)
            WorkButton(extractJob(opened, actions))
        },
    ) { modifier ->
        Column(modifier) {
            if (node.path.isNotEmpty()) {
                Text(
                    together("$archive \u203A ${node.path.replace("/", " \u203A ")}"),
                    color = quiet,
                    overflow = TextOverflow.StartEllipsis,
                    maxLines = 1,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            if (node.children.isEmpty()) {
                Message(R.drawable.ic_folder, stringResource(R.string.empty_folder), Modifier.weight(1f))
            } else {
                LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(vertical = Space.s)) {
                    // Two files can have one name, so the number is a part of the key
                    itemsIndexed(node.children, key = { at, child -> "$at ${child.path}" }) { _, child ->
                        NodeRow(child, opened, { actions.onChoose(child) }, { actions.onInside(child) })
                    }
                }
            }
        }
    }
}
