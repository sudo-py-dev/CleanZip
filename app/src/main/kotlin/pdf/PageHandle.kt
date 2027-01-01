package com.cleanfolder.app.pdf

import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.unit.IntOffset
import com.cleanfolder.app.R
import com.cleanfolder.app.ui.rememberFeel
import com.cleanfolder.app.ui.theme.Corner
import com.cleanfolder.app.ui.theme.Size
import com.cleanfolder.app.ui.theme.Space
import kotlin.math.roundToInt

/** The number of the page, at the side. Pull it, and the pages fly by. */
@Composable
internal fun PageHandle(
    page: Int,
    count: Int,
    /** How far the person is in the whole PDF. */
    part: () -> Float,
    /** How far it can go down, in pixels. */
    way: () -> Float,
    onPull: (isPulling: Boolean) -> Unit,
    onPage: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val feel = rememberFeel()
    var pulled by remember { mutableFloatStateOf(NOT_PULLED) } // why: the finger has it, and the page follows
    val last by rememberUpdatedState(page)
    val drag =
        rememberDraggableState { by ->
            pulled = (pulled + by / way().coerceAtLeast(1f)).coerceIn(0f, 1f)
            val next = (pulled * (count - 1)).roundToInt()
            if (next != last) onPage(next).also { feel.passed() }
        }
    val place = stringResource(R.string.page_of, page + 1, count)
    Surface(
        modifier
            .offset { IntOffset(0, (way() * if (pulled >= 0) pulled else part()).roundToInt()) }
            .draggable(drag, Orientation.Vertical, startDragImmediately = true, onDragStarted = {
                pulled = part()
                onPull(true)
            }, onDragStopped = {
                pulled = NOT_PULLED
                onPull(false)
            })
            .clearAndSetSemantics {
                contentDescription = place
                progressBarRangeInfo = ProgressBarRangeInfo(page.toFloat(), 0f..(count - 1).toFloat(), count - 2)
                setProgress { onPage(it.roundToInt().coerceIn(0, count - 1)).let { true } }
            },
        shape = RoundedCornerShape(topStart = Corner.sheet, bottomStart = Corner.sheet),
        color = MaterialTheme.colorScheme.primary,
        shadowElevation = Space.xs,
    ) {
        Row(
            Modifier.heightIn(min = Size.touchMin).padding(start = Space.l, end = Space.s),
            Arrangement.spacedBy(Space.s),
            Alignment.CenterVertically,
        ) {
            Text("\u2066${page + 1} / $count\u2069", style = MaterialTheme.typography.labelLarge)
            Icon(painterResource(R.drawable.ic_updown), null, Modifier.size(Size.iconSmall))
        }
    }
}

private const val NOT_PULLED = -1f
