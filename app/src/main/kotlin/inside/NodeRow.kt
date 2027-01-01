package com.cleanfolder.app.inside

import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.triStateToggleable
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.state.ToggleableState
import com.cleanfolder.app.R
import com.cleanfolder.app.desk.Opened
import com.cleanfolder.app.files.Kind
import com.cleanfolder.app.opening.Face
import com.cleanfolder.app.opening.FaceIcon
import com.cleanfolder.app.ui.ComingBox
import com.cleanfolder.app.ui.PlaceOf
import com.cleanfolder.app.ui.RowCheck
import com.cleanfolder.app.ui.ThingRow
import com.cleanfolder.app.ui.boxesOf
import com.cleanfolder.app.ui.sizeText

/** A touch opens a file or a folder, and a long press chooses it. From then on a touch on a file is enough. */
@Composable
fun NodeRow(
    node: Node,
    opened: Opened,
    onChoose: () -> Unit,
    onOpen: () -> Unit,
    /** A file is opened without extracting it. */
    onView: () -> Unit,
    modifier: Modifier = Modifier,
    /** Where it is, when the other lines are from other folders. */
    place: String? = null,
) {
    val isChosen = remember(node, opened.chosen) { chosenState(node, opened.chosen) }
    val isAtWork = opened.work != null
    val boxes = boxesOf(opened.chosen.isNotEmpty())
    val isTurned = !node.isFolder && opened.chosen.isNotEmpty()
    val face = nodeFace(node, opened)
    val canChoose = !isAtWork && node.files.isNotEmpty()
    val choose = stringResource(R.string.choose_name, node.name)
    val hold = onChoose.takeIf { canChoose }
    val touch =
        when {
            node.isFolder -> {
                val open = stringResource(R.string.open)
                Modifier.combinedClickable(
                    onClickLabel = open,
                    onLongClickLabel = choose,
                    onLongClick = hold,
                    onClick = onOpen,
                )
            }
            !canChoose -> Modifier
            isTurned -> Modifier.triStateToggleable(isChosen, role = Role.Checkbox, onClick = onChoose)
            else -> Modifier.combinedClickable(onLongClickLabel = choose, onLongClick = hold, onClick = onView)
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
    val isTinted = isChosen == ToggleableState.On
    ThingRow(
        { FaceIcon(node.kind, face) },
        node.name,
        fact,
        modifier
            .then(if (isTinted) Modifier.background(soft) else Modifier)
            .then(touch),
        under = { if (!place.isNullOrEmpty()) PlaceOf(place) },
    ) { ComingBox(boxes) { RowCheck(isChosen, choose, onChoose.takeIf { canChoose && !isTurned }) } }
}

/** The first photos of an archive are read already. */
@Composable
private fun nodeFace(
    node: Node,
    opened: Opened,
): Face? {
    val shot = opened.pictures.find { it.index == node.files.firstOrNull() && node.kind != Kind.FOLDER } ?: return null
    return remember(shot) { Face(shot.picture, isPreview = true) }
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
