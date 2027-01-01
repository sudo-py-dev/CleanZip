package com.cleanfolder.app.fill

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.collapse
import androidx.compose.ui.semantics.expand
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.state.ToggleableState
import com.cleanfolder.app.R
import com.cleanfolder.app.files.Item
import com.cleanfolder.app.files.Kind
import com.cleanfolder.app.folders.wayTo
import com.cleanfolder.app.opening.FaceIcon
import com.cleanfolder.app.opening.faceOf
import com.cleanfolder.app.ui.BIG_TEXT
import com.cleanfolder.app.ui.ComingBox
import com.cleanfolder.app.ui.PlaceOf
import com.cleanfolder.app.ui.PlainIcon
import com.cleanfolder.app.ui.RowCheck
import com.cleanfolder.app.ui.SmoothBar
import com.cleanfolder.app.ui.ThingRow
import com.cleanfolder.app.ui.dateText
import com.cleanfolder.app.ui.short
import com.cleanfolder.app.ui.sizeText
import com.cleanfolder.app.ui.theme.Motion
import com.cleanfolder.app.ui.theme.Size
import com.cleanfolder.app.ui.theme.Space

/** One kind of file, and how much of the phone it takes. */
@Composable
internal fun ShareRow(
    share: Share,
    isOpen: Boolean,
    /** Null: nothing is behind it. */
    onPress: (() -> Unit)?,
    modifier: Modifier,
) {
    val turn = animateFloatAsState(if (isOpen) HALF_TURN else 0f, Motion.soft(), label = "turn")
    val isBig = LocalDensity.current.fontScale >= BIG_TEXT
    val number = share.size?.let { sizeText(it) }
    val press =
        if (onPress == null) {
            Modifier
        } else {
            Modifier.clickable(onClick = onPress).semantics {
                val act = { onPress().let { true } }
                if (isOpen) collapse(action = act) else expand(action = act)
            }
        }
    ThingRow({ PlainIcon(share.icon, share.color) }, share.name, number.takeIf { isBig }, modifier.then(press)) {
        if (!isBig && number != null) Text(number, style = MaterialTheme.typography.titleSmall)
        // What does not open keeps the place, so all sizes end on one line
        val spin =
            Modifier.padding(horizontal = Space.m).size(Size.iconSmall).graphicsLayer {
                rotationZ = turn.value
                alpha = if (onPress == null) 0f else 1f
            }
        Icon(painterResource(R.drawable.ic_down), null, spin, MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** A touch looks at it, and a long press chooses it. From then on a touch is enough. */
@Composable
internal fun FileRow(
    item: Item,
    isTicked: Boolean,
    actions: FillActions,
    boxes: State<Float>,
    /** Some file is chosen already. */
    isChoosing: Boolean,
    modifier: Modifier,
    /** With the whole way to it, where the name alone tells nothing. */
    hasWay: Boolean = false,
) {
    val name = item.file.name
    val colors = MaterialTheme.colorScheme
    val way = wayTo(item.file.parentFile)
    val more = if (hasWay) dateText(item.time) else short(way.name)
    val choose = stringResource(R.string.choose_name, name)
    val tick = { actions.onTick(item.file) }
    val isEmpty = item.isFolder && item.amount == 0L
    val size = if (isEmpty) stringResource(R.string.empty_one) else sizeText(item.amount ?: 0)
    val touch =
        if (isChoosing) {
            Modifier.toggleable(isTicked, role = Role.Checkbox) { tick() }
        } else {
            Modifier.combinedClickable(onLongClickLabel = choose, onLongClick = tick) { actions.onLook(item) }
        }
    ThingRow(
        { FaceIcon(item.kind, if (item.kind == Kind.ARCHIVE) null else faceOf(name, item.file)) },
        name,
        "$size \u00B7 $more",
        modifier
            .background(if (isTicked) colors.secondaryContainer else colors.background)
            .then(touch),
        under = { if (hasWay) PlaceOf(way.path) },
    ) {
        ComingBox(boxes) { RowCheck(ToggleableState(isTicked), choose) }
    }
}

/** How far the comparing is. */
@Composable
internal fun Comparing(part: Float) =
    Column(Modifier.fillMaxWidth().padding(Space.l), Arrangement.spacedBy(Space.m)) {
        Text(stringResource(R.string.comparing), style = MaterialTheme.typography.bodyMedium)
        SmoothBar(part)
    }

internal const val HALF_TURN = 180f
