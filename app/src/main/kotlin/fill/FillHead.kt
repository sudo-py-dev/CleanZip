package com.cleanzip.app.fill

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.LayoutDirection
import com.cleanzip.app.R
import com.cleanzip.app.desk.Filled
import com.cleanzip.app.folders.usedText
import com.cleanzip.app.ui.Chips
import com.cleanzip.app.ui.lineBelow
import com.cleanzip.app.ui.sizeText
import com.cleanzip.app.ui.theme.Corner
import com.cleanzip.app.ui.theme.Motion
import com.cleanzip.app.ui.theme.Size
import com.cleanzip.app.ui.theme.Space
import java.io.File

/** How full it is, and with what: the same colors as the lines below. */
@Composable
internal fun FillHead(
    filled: Filled,
    shares: List<Share>,
    onStorage: (File) -> Unit,
) = Column(
    Modifier
        .fillMaxWidth()
        .background(MaterialTheme.colorScheme.surfaceContainer)
        .lineBelow()
        .padding(Space.l),
    Arrangement.spacedBy(Space.m),
) {
    if (filled.storages.size > 1) {
        val phone = stringResource(R.string.phone)
        val card = stringResource(R.string.memory_card)
        Chips(
            filled.storages.mapIndexed { at, it ->
                it to
                    if (at ==
                        0
                    ) {
                        phone
                    } else {
                        card
                    }
            },
            filled.fill.storage,
            onStorage,
        )
    }
    FullBar(filled, shares)
}

@Composable
internal fun FullBar(
    filled: Filled,
    shares: List<Share>,
) {
    val space = filled.fill.space ?: return
    FlowRow(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, itemVerticalAlignment = Alignment.CenterVertically) {
        Text(usedText(space), style = MaterialTheme.typography.titleMedium)
        val free = stringResource(R.string.is_free, sizeText(space.all - space.used))
        Text(free, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
    }
    val bar = shares.filterNot { it.isAgain }
    val parts = bar.map { it.color to gliding((it.size ?: 0).toFloat() / space.all) }
    val empty = MaterialTheme.colorScheme.surfaceVariant
    Column(
        Modifier.fillMaxWidth().height(Size.fillBar).clip(RoundedCornerShape(Corner.preview)).drawBehind {
            drawRect(empty)
            var from = 0f // why: each part begins where the one before it ends
            parts.forEach { (color, part) ->
                val wide = size.width * part.value
                val start = if (layoutDirection == LayoutDirection.Rtl) size.width - from - wide else from
                drawRect(color, Offset(start, 0f), size.copy(width = (wide - Size.line.toPx()).coerceAtLeast(0f)))
                from += wide
            }
        },
    ) {}
}

/** It can become smaller too, when something was deleted. */
@Composable
internal fun gliding(part: Float) = animateFloatAsState(part, Motion.calm(), label = "part")
