package com.cleanzip.app.folders

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.cleanzip.app.R
import com.cleanzip.app.desk.Inside
import com.cleanzip.app.desk.Opened
import com.cleanzip.app.inside.NodeRow
import com.cleanzip.app.ui.PlainIcon
import com.cleanzip.app.ui.ThingRow
import com.cleanzip.app.ui.lineBelow
import com.cleanzip.app.ui.short
import com.cleanzip.app.ui.sizeText
import com.cleanzip.app.ui.theme.Space

/** What comes out from under the cover: photos, the first lines, and how much it is. */
@Composable
internal fun OpenedBody(
    opened: Opened,
    actions: FoldersActions,
) {
    val inside = opened.inside ?: return
    Column(Modifier.fillMaxWidth()) {
        if (opened.pictures.isNotEmpty()) Photos(opened)
        val nodes = inside.start.children
        nodes.take(MOST_LINES).forEach { node ->
            NodeRow(
                node,
                opened,
                onChoose = { actions.onChoose(node) },
                onOpen = { actions.onInside(node) },
                onView = { actions.onView(node, it) },
                isUnder = true,
            )
        }
        if (nodes.size > MOST_LINES) AllRow(inside) { actions.onInside(inside.start) }
        inside.contents.missing?.let { Missing(it) }
    }
}

/** More than these are a touch away. */
internal const val MOST_LINES = 4

@Composable
private fun AllRow(
    inside: Inside,
    onClick: () -> Unit,
) {
    val count = inside.start.files.size
    val color = MaterialTheme.colorScheme.secondary
    ThingRow(
        { PlainIcon(R.drawable.ic_list, color) },
        stringResource(R.string.show_all),
        pluralStringResource(R.plurals.files, count, count),
        Modifier.lineBelow().clickable(onClick = onClick),
        start = Space.xl,
    )
}

@Composable
private fun Missing(part: String) =
    Text(
        stringResource(R.string.missing_part, short(part)),
        Modifier.fillMaxWidth().lineBelow().padding(Space.l),
        MaterialTheme.colorScheme.error,
        style = MaterialTheme.typography.bodyMedium,
    )

@Composable
internal fun howMuch(
    inside: Inside,
    opened: Opened,
): String {
    val chosen = opened.chosen
    if (chosen.isEmpty()) {
        return stringResource(R.string.sizes, sizeText(inside.contents.weight), sizeText(inside.contents.size))
    }
    val size = inside.contents.files.sumOf { if (it.index in chosen) it.size ?: 0 else 0 }
    return pluralStringResource(R.plurals.chosen, chosen.size, chosen.size, sizeText(size))
}
