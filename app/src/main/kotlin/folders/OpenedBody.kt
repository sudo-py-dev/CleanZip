package com.cleanzip.app.folders

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import com.cleanzip.app.R
import com.cleanzip.app.desk.Inside
import com.cleanzip.app.desk.Opened
import com.cleanzip.app.desk.Work
import com.cleanzip.app.inside.NodeRow
import com.cleanzip.app.ui.ThingRow
import com.cleanzip.app.ui.gliding
import com.cleanzip.app.ui.sizeText
import com.cleanzip.app.ui.theme.Corner
import com.cleanzip.app.ui.theme.Space
import com.cleanzip.app.ui.together

/** What comes out from under the cover: photos, the first lines, and how much it is. */
@Composable
internal fun OpenedBody(
    opened: Opened,
    actions: FoldersActions,
) {
    val inside = opened.inside ?: return
    Column(Modifier.fillMaxWidth().padding(bottom = Space.m)) {
        if (opened.pictures.isNotEmpty()) Photos(opened)
        val nodes = inside.start.children
        nodes.take(MOST_LINES).forEach { node ->
            NodeRow(node, opened, onChoose = { actions.onChoose(node) }, onOpen = { actions.onInside(node) })
        }
        if (nodes.size > MOST_LINES) AllRow(inside) { actions.onInside(inside.start) }
        inside.contents.missing?.let { Line(stringResource(R.string.missing_part, together(it)), isError = true) }
        Line(howMuch(inside, opened))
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
    ThingRow(
        R.drawable.ic_archive,
        stringResource(R.string.show_all),
        pluralStringResource(R.plurals.files, count, count),
        Modifier.clip(RoundedCornerShape(Corner.card)).clickable(onClick = onClick),
    )
}

@Composable
private fun Line(
    text: String,
    isError: Boolean = false,
) = Text(
    text,
    Modifier.fillMaxWidth().padding(horizontal = Space.l, vertical = Space.xs),
    if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
    textAlign = TextAlign.Center,
    style = MaterialTheme.typography.bodyMedium,
)

@Composable
internal fun howMuch(
    inside: Inside,
    opened: Opened,
): String {
    opened.work?.let { return howFar(it) }
    val chosen = opened.chosen
    if (chosen.isEmpty()) {
        return stringResource(R.string.sizes, sizeText(inside.contents.weight), sizeText(inside.contents.size))
    }
    val size = inside.contents.files.sumOf { if (it.index in chosen) it.size ?: 0 else 0 }
    return pluralStringResource(R.plurals.chosen, chosen.size, chosen.size, sizeText(size))
}

/** The number runs together with the button. */
@Composable
private fun howFar(work: Work): String {
    val part by gliding(work.part)
    val done = stringResource(R.string.done_of, sizeText((work.size * part.toDouble()).toLong()), sizeText(work.size))
    val left = work.secondsLeft ?: return done
    val time =
        if (left < 60) {
            pluralStringResource(R.plurals.seconds_left, left, left)
        } else {
            pluralStringResource(R.plurals.minutes_left, (left + 30) / 60, (left + 30) / 60)
        }
    return "$done, $time"
}
