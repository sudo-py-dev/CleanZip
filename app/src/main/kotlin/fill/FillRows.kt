package com.cleanzip.app.fill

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
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.collapse
import androidx.compose.ui.semantics.expand
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.unit.LayoutDirection
import com.cleanzip.app.R
import com.cleanzip.app.files.Item
import com.cleanzip.app.files.Kind
import com.cleanzip.app.folders.wayTo
import com.cleanzip.app.opening.FaceIcon
import com.cleanzip.app.opening.faceOf
import com.cleanzip.app.ui.BIG_TEXT
import com.cleanzip.app.ui.ComingBox
import com.cleanzip.app.ui.PlaceOf
import com.cleanzip.app.ui.PlainIcon
import com.cleanzip.app.ui.RowCheck
import com.cleanzip.app.ui.SmoothBar
import com.cleanzip.app.ui.ThingRow
import com.cleanzip.app.ui.dateText
import com.cleanzip.app.ui.lineBelow
import com.cleanzip.app.ui.short
import com.cleanzip.app.ui.sizeText
import com.cleanzip.app.ui.theme.Motion
import com.cleanzip.app.ui.theme.Size
import com.cleanzip.app.ui.theme.Space

@Composable
internal fun ShareRow(
    share: Share,
    most: Long,
    isOpen: Boolean,
    /** Null: nothing is behind it. */
    onPress: (() -> Unit)?,
    modifier: Modifier,
) {
    val size = share.size
    val part = gliding(if (share.isAgain || size == null || most == 0L) 0f else size.toFloat() / most)
    val turn = animateFloatAsState(if (isOpen) HALF_TURN else 0f, Motion.soft(), label = "turn")
    val isBig = LocalDensity.current.fontScale >= BIG_TEXT
    val about = share.about?.let { stringResource(it) }
    val number = size?.let { sizeText(it) }
    val press =
        if (onPress == null) {
            Modifier
        } else {
            Modifier.clickable(onClick = onPress).semantics {
                if (share.line == null) return@semantics
                val act = { onPress().let { true } }
                if (isOpen) collapse(action = act) else expand(action = act)
            }
        }
    ThingRow(
        { PlainIcon(share.icon, if (share.isAgain) MaterialTheme.colorScheme.secondary else share.color) },
        share.name,
        if (isBig) number else about,
        modifier
            .background(MaterialTheme.colorScheme.background)
            .drawBehind {
                val wide = this.size.width * part.value
                val start = if (layoutDirection == LayoutDirection.Rtl) this.size.width - wide else 0f
                drawRect(share.color, Offset(start, 0f), this.size.copy(width = wide), alpha = SOFT)
            }.lineBelow()
            .then(press),
    ) {
        if (!isBig && number != null) Text(number, style = MaterialTheme.typography.bodyMedium)
        val icon = if (share.line == null) R.drawable.ic_chevron_right else R.drawable.ic_down
        val spin = Modifier.padding(horizontal = Space.m).size(Size.iconSmall).graphicsLayer { rotationZ = turn.value }
        val color = MaterialTheme.colorScheme.onSurfaceVariant
        // What does not open keeps the place, so all sizes end on one line
        Icon(painterResource(icon), null, spin.graphicsLayer { alpha = if (onPress == null) 0f else 1f }, color)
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
            .background(if (isTicked) colors.secondaryContainer else colors.surfaceContainer)
            .lineBelow()
            .then(touch),
        under = { if (hasWay) PlaceOf(way.path) },
    ) {
        ComingBox(boxes) { RowCheck(ToggleableState(isTicked), choose) }
    }
}

/** How far the comparing is. */
@Composable
internal fun Comparing(part: Float) =
    Column(Modifier.fillMaxWidth().lineBelow().padding(Space.l), Arrangement.spacedBy(Space.m)) {
        Text(stringResource(R.string.comparing), style = MaterialTheme.typography.bodyMedium)
        SmoothBar(part)
    }

@Composable
internal fun Quiet(text: String) =
    Text(
        text,
        remember { Modifier.fillMaxWidth().padding(Space.l, Space.m) },
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        style = MaterialTheme.typography.bodyMedium,
    )

internal const val HALF_TURN = 180f
private const val SOFT = 0.18f
