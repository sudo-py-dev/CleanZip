package com.cleanzip.app.inside

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.triStateToggleable
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.unit.LayoutDirection
import com.cleanzip.app.R
import com.cleanzip.app.desk.Opened
import com.cleanzip.app.folders.DoneMark
import com.cleanzip.app.live.rises
import com.cleanzip.app.ui.KindIcon
import com.cleanzip.app.ui.PlaceOf
import com.cleanzip.app.ui.RowCheck
import com.cleanzip.app.ui.ThingRow
import com.cleanzip.app.ui.lineBelow
import com.cleanzip.app.ui.sizeText
import com.cleanzip.app.ui.theme.Motion
import com.cleanzip.app.ui.theme.Size
import com.cleanzip.app.ui.theme.Space

/** A file is chosen by a touch on its line. A folder opens, and its box chooses all in it. */
@Composable
fun NodeRow(
    node: Node,
    opened: Opened,
    onChoose: () -> Unit,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
    /** Where it is, when the other lines are from other folders. */
    place: String? = null,
    /** It hangs under its archive in the list. */
    isUnder: Boolean = false,
) {
    val isChosen = remember(node, opened.chosen) { chosenState(node, opened.chosen) }
    val isAtWork = opened.work != null
    val touch =
        when {
            node.isFolder -> Modifier.clickable(onClickLabel = stringResource(R.string.open), onClick = onOpen)
            isAtWork || node.files.isEmpty() -> Modifier
            else -> Modifier.triStateToggleable(isChosen, role = Role.Checkbox, onClick = onChoose)
        }
    val fact =
        if (node.isFolder) {
            pluralStringResource(
                R.plurals.files,
                node.files.size,
                node.files.size,
            )
        } else {
            sizeText(node.size)
        }
    val soft = MaterialTheme.colorScheme.secondaryContainer
    val isTinted = isChosen == ToggleableState.On && !isAtWork
    ThingRow(
        { Box(Modifier.rises(node.path, node.kind, isTinted)) { KindIcon(node.kind) } },
        node.name,
        fact,
        modifier
            .then(if (isTinted) Modifier.background(soft) else Modifier)
            .filling(node, opened)
            .lineBelow()
            .then(touch),
        start = if (isUnder) Space.xl else Space.l,
        under = { if (!place.isNullOrEmpty()) PlaceOf(place) },
    ) { Mark(node, isChosen, opened, onChoose) }
}

/** The line fills while its files come out. */
@Composable
private fun Modifier.filling(
    node: Node,
    opened: Opened,
): Modifier {
    val part by animateFloatAsState(partOut(node, opened), Motion.glide(), label = "out")
    val color = MaterialTheme.colorScheme.tertiaryContainer
    return drawBehind {
        val wide = size.width * part
        val start = if (layoutDirection == LayoutDirection.Rtl) size.width - wide else 0f
        if (part > 0f) drawRect(color, Offset(start, 0f), size.copy(width = wide))
    }
}

/** 0 for what was not chosen, because it stays in the archive. */
internal fun partOut(
    node: Node,
    opened: Opened,
): Float {
    val work = opened.work ?: return 0f
    if (chosenState(node, opened.chosen) == ToggleableState.Off && opened.chosen.isNotEmpty()) return 0f
    return node.partDone(work.reached)
}

/** On a folder it can be pressed by itself, because the line opens the folder. */
@Composable
private fun Mark(
    node: Node,
    state: ToggleableState,
    opened: Opened,
    onChoose: () -> Unit,
) {
    if (opened.work == null && node.files.isNotEmpty()) {
        RowCheck(state, stringResource(R.string.choose_name, node.name), onChoose.takeIf { node.isFolder })
    } else {
        Box(Modifier.size(Size.touchMin), Alignment.Center) {
            if (partOut(node, opened) >= 1f && node.files.isNotEmpty()) DoneMark()
        }
    }
}

internal fun chosenState(
    node: Node,
    chosen: Set<Int>,
): ToggleableState {
    if (chosen.isEmpty() || node.files.isEmpty()) return ToggleableState.Off
    val count = node.files.count { it in chosen }
    return when (count) {
        0 -> ToggleableState.Off
        node.files.size -> ToggleableState.On
        else -> ToggleableState.Indeterminate
    }
}
