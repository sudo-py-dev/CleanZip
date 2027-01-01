package com.cleanfolder.app.fill

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.LayoutDirection
import com.cleanfolder.app.R
import com.cleanfolder.app.desk.Filled
import com.cleanfolder.app.home.gliding
import com.cleanfolder.app.ui.Chips
import com.cleanfolder.app.ui.sizeText
import com.cleanfolder.app.ui.softCard
import com.cleanfolder.app.ui.theme.Motion
import com.cleanfolder.app.ui.theme.Size
import com.cleanfolder.app.ui.theme.Space
import java.io.File

/** How much can go, and how full the phone is, with the colors of the lines below. */
@Composable
internal fun FillHead(
    filled: Filled,
    shares: List<Share>,
    onStorage: (File) -> Unit,
) {
    if (filled.storages.size > 1) {
        val names = listOf(stringResource(R.string.phone), stringResource(R.string.memory_card))
        Box(Modifier.padding(Space.l, Space.s)) {
            val all = filled.storages.mapIndexed { at, it -> it to names[at.coerceAtMost(1)] }
            Chips(all, filled.fill.storage, onStorage)
        }
    }
    val colors = MaterialTheme.colorScheme
    Column(Modifier.softCard().padding(Space.l), Arrangement.spacedBy(Space.s)) {
        Column {
            val isKnown = filled.fill.isDone || filled.free > 0
            val big = if (isKnown) gliding(filled.free) else "\u2026"
            Text(big, color = colors.secondary, style = MaterialTheme.typography.headlineLarge)
            val about = stringResource(R.string.can_be_free)
            Text(about, color = colors.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
        }
        val space = filled.fill.space ?: return@Column
        FullBar(space.all, shares)
        FlowRow(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
            listOf(
                stringResource(R.string.used_of, sizeText(space.used), sizeText(space.all)),
                stringResource(R.string.is_free, sizeText(space.all - space.used)),
            ).forEach { Text(it, color = colors.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium) }
        }
    }
}

@Composable
private fun FullBar(
    all: Long,
    shares: List<Share>,
) {
    val parts = shares.map { it.color to gliding((it.size ?: 0).toFloat() / all) }
    val empty = MaterialTheme.colorScheme.surfaceVariant
    Spacer(
        Modifier.fillMaxWidth().height(Size.fillBar).clip(CircleShape).drawBehind {
            drawRect(empty)
            var from = 0f // why: each part begins where the one before it ends
            parts.forEach { (color, part) ->
                val wide = size.width * part.value
                val start = if (layoutDirection == LayoutDirection.Rtl) size.width - from - wide else from
                drawRect(color, Offset(start, 0f), size.copy(width = (wide - Size.line.toPx()).coerceAtLeast(0f)))
                from += wide
            }
        },
    )
}

/** It can become smaller too, when something was deleted. */
@Composable
internal fun gliding(part: Float) = animateFloatAsState(part, Motion.calm(), label = "part")
