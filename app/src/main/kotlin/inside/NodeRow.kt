package com.cleanzip.app.inside

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.triStateToggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.unit.LayoutDirection
import com.cleanzip.app.R
import com.cleanzip.app.desk.Opened
import com.cleanzip.app.files.Kind
import com.cleanzip.app.live.rises
import com.cleanzip.app.opening.Face
import com.cleanzip.app.opening.FaceIcon
import com.cleanzip.app.opening.faceOf
import com.cleanzip.app.ui.ComingBox
import com.cleanzip.app.ui.PlaceOf
import com.cleanzip.app.ui.RowCheck
import com.cleanzip.app.ui.ThingRow
import com.cleanzip.app.ui.boxesOf
import com.cleanzip.app.ui.lineBelow
import com.cleanzip.app.ui.sizeText
import com.cleanzip.app.ui.theme.Motion
import com.cleanzip.app.ui.theme.Size
import com.cleanzip.app.ui.theme.Space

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
    val boxes = boxesOf(isAtWork || opened.chosen.isNotEmpty())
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
    val isTinted = isChosen == ToggleableState.On && !isAtWork
    ThingRow(
        { Box(Modifier.rises(node.path, node.kind, isTinted, face)) { FaceIcon(node.kind, face) } },
        node.name,
        fact,
        modifier
            .then(if (isTinted) Modifier.background(soft) else Modifier)
            .filling(node, opened)
            .lineBelow()
            .then(touch),
        under = { if (!place.isNullOrEmpty()) PlaceOf(place) },
    ) { ComingBox(boxes) { Mark(node, isChosen, opened, onChoose.takeUnless { isTurned }) } }
}

/** The first photos of an archive are read already. Of all others the app is known. */
@Composable
private fun nodeFace(
    node: Node,
    opened: Opened,
): Face? {
    if (node.kind == Kind.FOLDER || node.kind == Kind.ARCHIVE) return null
    val app = faceOf(node.name, null)
    val shot = opened.pictures.find { it.index == node.files.first() }
    return remember(shot, app) { shot?.let { Face(it.picture, isPreview = true) } ?: app }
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

/** Without [onChoose] the whole line chooses. */
@Composable
private fun Mark(
    node: Node,
    state: ToggleableState,
    opened: Opened,
    onChoose: (() -> Unit)?,
) {
    if (opened.work == null && node.files.isNotEmpty()) {
        RowCheck(state, stringResource(R.string.choose_name, node.name), onChoose)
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

@Composable
private fun DoneMark() {
    val colors = MaterialTheme.colorScheme
    Box(Modifier.size(Size.check).background(colors.tertiary, CircleShape), Alignment.Center) {
        Icon(painterResource(R.drawable.ic_check), null, Modifier.padding(Space.hair).fillMaxSize(), colors.onTertiary)
    }
}
