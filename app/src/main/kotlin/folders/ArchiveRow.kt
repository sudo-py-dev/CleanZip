package com.cleanzip.app.folders

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColor
import androidx.compose.animation.core.Transition
import androidx.compose.animation.core.updateTransition
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import com.cleanzip.app.R
import com.cleanzip.app.desk.Opened
import com.cleanzip.app.files.Item
import com.cleanzip.app.ui.RowInk
import com.cleanzip.app.ui.ThingRow
import com.cleanzip.app.ui.theme.Corner
import com.cleanzip.app.ui.theme.Motion
import com.cleanzip.app.ui.theme.Size

/**
 * The heart of the app. An archive is a line like the others. A touch turns it into a cobalt cover with the teeth of a
 * zipper, the list parts, and what is inside comes out under it.
 */
@Composable
internal fun ArchiveRow(
    item: Item,
    opened: Opened?,
    /** Just made, and green like everything new. */
    isFresh: Boolean,
    actions: FoldersActions,
    modifier: Modifier,
) {
    val change = updateTransition(opened != null, label = "archive")
    val hasInside = opened?.inside != null
    // What was in it stays on the screen while it closes
    var last by remember { mutableStateOf(opened) } // why: Compose keeps it in here
    if (hasInside) last = opened
    val shape = RoundedCornerShape(Corner.card)
    val body by change.color("body") { if (it) surfaceContainer else background }
    Column(modifier.clip(shape).background(body)) {
        val cover by change.color("cover") {
            if (it) {
                primary
            } else if (isFresh) {
                tertiaryContainer
            } else {
                background
            }
        }
        val said = stringResource(if (opened != null) R.string.is_open else R.string.is_closed)
        ThingRow(
            item.kind.icon,
            item.file.name,
            factOf(item),
            Modifier
                .clip(shape)
                .background(cover)
                .combinedClickable(
                    onLongClickLabel = stringResource(R.string.choose_name, item.file.name),
                    onLongClick = { actions.onPick(item) },
                ) { actions.onItem(item) }
                .semantics { stateDescription = said },
            change.coverInk(isFresh),
        )
        AnimatedVisibility(
            hasInside,
            enter = expandVertically(Motion.open(), Alignment.Bottom) + fadeIn(Motion.calm()),
            exit = shrinkVertically(Motion.calm(), Alignment.Bottom) + fadeOut(Motion.calm()),
        ) {
            Column {
                Teeth(cover)
                last?.let { OpenedBody(it, actions) }
            }
        }
    }
}

@Composable
private fun Transition<Boolean>.color(
    name: String,
    pick: androidx.compose.material3.ColorScheme.(Boolean) -> Color,
) = animateColor({ Motion.calm() }, label = name) { MaterialTheme.colorScheme.pick(it) }

@Composable
private fun Transition<Boolean>.coverInk(isFresh: Boolean): RowInk {
    val text by color("text") { if (it) onPrimary else onSurface }
    val quiet by color("quiet") {
        if (it) {
            onPrimary
        } else if (isFresh) {
            tertiary
        } else {
            onSurfaceVariant
        }
    }
    val icon by color("icon") {
        if (it) {
            onPrimary
        } else if (isFresh) {
            tertiary
        } else {
            secondary
        }
    }
    val box by
        color("box") {
            if (it) {
                onPrimary.copy(alpha = ON_COVER)
            } else if (isFresh) {
                background
            } else {
                secondaryContainer
            }
        }
    return RowInk(text, quiet, icon, box)
}

private const val ON_COVER = 0.2f

/** The lower edge of the cover. */
@Composable
private fun Teeth(color: Color) =
    Spacer(
        Modifier.fillMaxWidth().height(Size.toothHigh).drawBehind {
            val step = Size.toothStep.toPx()
            val edge = Corner.card.toPx()
            val tooth = size.copy(width = Size.toothWide.toPx())
            val count = ((size.width - 2 * edge) / step).toInt()
            // In the middle, so both ends are the same
            val start = (size.width - count * step + step - tooth.width) / 2
            repeat(
                count,
            ) { drawRoundRect(color, Offset(start + it * step, 0f), tooth, CornerRadius(Corner.tooth.toPx())) }
        },
    )
