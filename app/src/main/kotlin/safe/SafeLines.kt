package com.cleanfolder.app.safe

import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.triStateToggleable
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.state.ToggleableState
import com.cleanfolder.app.R
import com.cleanfolder.app.desk.Guarded
import com.cleanfolder.app.desk.SafeLine
import com.cleanfolder.app.opening.FaceIcon
import com.cleanfolder.app.ui.ComingBox
import com.cleanfolder.app.ui.Message
import com.cleanfolder.app.ui.PlaceOf
import com.cleanfolder.app.ui.RowCheck
import com.cleanfolder.app.ui.ThingRow
import com.cleanfolder.app.ui.boxesOf
import com.cleanfolder.app.ui.dateText
import com.cleanfolder.app.ui.roomBelow
import com.cleanfolder.app.ui.sizeText
import com.cleanfolder.app.ui.softCard
import com.cleanfolder.app.ui.theme.Motion
import com.cleanfolder.app.ui.theme.Size
import com.cleanfolder.app.ui.theme.Space

@Composable
internal fun Lines(
    safe: Guarded,
    lines: List<SafeLine>,
    actions: SafeActions,
    modifier: Modifier,
    hasHead: Boolean = false,
    /** They are from many folders. */
    hasPlace: Boolean = false,
) {
    if (lines.isEmpty()) return Message(R.drawable.ic_lock, stringResource(R.string.safe_empty), modifier)
    val boxes = boxesOf(safe.chosen.isNotEmpty())
    LazyColumn(modifier, contentPadding = roomBelow()) {
        if (hasHead) item(HEAD) { Head(safe) }
        items(lines, key = { it.way }) { line ->
            val moves = Modifier.animateItem(placementSpec = Motion.open())
            LineRow(line, stateOf(line, safe.chosen), safe.chosen.isNotEmpty(), boxes, actions, moves, hasPlace)
        }
    }
}

private const val HEAD = "head"

private fun stateOf(
    line: SafeLine,
    chosen: Set<String>,
) = when (line.all.count { it.way in chosen }) {
    0 -> ToggleableState.Off
    line.all.size -> ToggleableState.On
    else -> ToggleableState.Indeterminate
}

/** How much is in it, and that nobody has to lock it. */
@Composable
private fun Head(safe: Guarded) =
    Row(
        Modifier.softCard().padding(Space.l, Space.m),
        Arrangement.spacedBy(Space.m),
        Alignment.CenterVertically,
    ) {
        val colors = MaterialTheme.colorScheme
        Box(Modifier.width(Size.lead)) {
            Icon(painterResource(R.drawable.ic_lock), null, Modifier.size(Size.icon), colors.secondary)
        }
        Column {
            val files = pluralStringResource(R.plurals.files, safe.count, safe.count)
            Text("$files \u00B7 ${sizeText(safe.size)}", style = MaterialTheme.typography.titleMedium)
            Text(
                stringResource(R.string.locks_again),
                color = colors.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }

/** A touch opens, a long press chooses. While something is chosen, a touch on a file chooses too. */
@Composable
private fun LineRow(
    line: SafeLine,
    state: ToggleableState,
    isChoosing: Boolean,
    boxes: State<Float>,
    actions: SafeActions,
    modifier: Modifier,
    hasPlace: Boolean,
) {
    val colors = MaterialTheme.colorScheme
    val choose = stringResource(R.string.choose_name, line.name)
    val turn = { actions.onTurn(line) }
    val isTurned = isChoosing && !line.isFolder
    val touch =
        if (isTurned) {
            Modifier.triStateToggleable(state, role = Role.Checkbox, onClick = turn)
        } else {
            Modifier.combinedClickable(
                onLongClickLabel = choose,
                onLongClick = turn,
                onClick = { actions.onOpen(line) },
            )
        }
    val fact =
        if (line.isFolder) {
            pluralStringResource(R.plurals.files, line.files, line.files)
        } else {
            listOf(sizeText(line.size), dateText(line.time)).filter { it.isNotEmpty() }.joinToString(" \u00B7 ")
        }
    val place = line.way.substringBeforeLast('/', "")
    ThingRow(
        { FaceIcon(line.kind, null) },
        line.name,
        fact,
        modifier
            .background(if (state == ToggleableState.On) colors.secondaryContainer else colors.background)
            .then(touch),
        under = { if (hasPlace && place.isNotEmpty()) PlaceOf(place) },
    ) { ComingBox(boxes) { RowCheck(state, choose, turn.takeIf { !isTurned }) } }
}
