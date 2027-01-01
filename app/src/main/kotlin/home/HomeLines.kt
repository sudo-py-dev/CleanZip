package com.cleanzip.app.home

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.cleanzip.app.R
import com.cleanzip.app.folders.Storage
import com.cleanzip.app.folders.usedText
import com.cleanzip.app.ui.PlainIcon
import com.cleanzip.app.ui.SmoothBar
import com.cleanzip.app.ui.ThingRow
import com.cleanzip.app.ui.givesWay
import com.cleanzip.app.ui.lineBelow
import com.cleanzip.app.ui.sizeText
import com.cleanzip.app.ui.theme.Corner
import com.cleanzip.app.ui.theme.Motion
import com.cleanzip.app.ui.theme.Size
import com.cleanzip.app.ui.theme.Space

/** A size that is counted again goes there smoothly. */
@Composable
internal fun gliding(size: Long): String {
    val now by animateFloatAsState(size.toFloat(), Motion.calm(), label = "size")
    return sizeText(if (now == size.toFloat()) size else now.toLong().coerceAtLeast(0))
}

/** The one thing to press here. */
@Composable
internal fun CleanLine(
    free: Long,
    onPress: () -> Unit,
) {
    val touch = remember { MutableInteractionSource() }
    val colors = MaterialTheme.colorScheme
    Surface(
        onPress,
        Modifier.padding(Space.l, Space.l, Space.l, Space.s).fillMaxWidth().givesWay(touch),
        shape = RoundedCornerShape(Corner.card),
        color = colors.primary,
        interactionSource = touch,
    ) {
        Row(
            Modifier.heightIn(min = Size.row).padding(Space.m, Space.m),
            Arrangement.spacedBy(Space.m),
            Alignment.CenterVertically,
        ) {
            Icon(painterResource(R.drawable.ic_broom), null, Modifier.size(Size.icon))
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.clean_phone), style = MaterialTheme.typography.titleMedium)
                val about =
                    if (free >
                        0
                    ) {
                        stringResource(R.string.can_free, gliding(free))
                    } else {
                        stringResource(R.string.free_about)
                    }
                Text(about, style = MaterialTheme.typography.bodyMedium)
            }
            Icon(painterResource(R.drawable.ic_chevron_right), null, Modifier.size(Size.iconSmall))
        }
    }
}

@Composable
internal fun StorageRow(
    storage: Storage,
    onPress: () -> Unit,
) {
    val space = storage.space
    ThingRow(
        {
            val icon = if (storage.isCard) R.drawable.ic_sd_card else R.drawable.ic_phone
            PlainIcon(icon, MaterialTheme.colorScheme.secondary)
        },
        storage.name,
        space?.let { usedText(it) },
        Modifier.background(MaterialTheme.colorScheme.background).lineBelow().clickable(onClick = onPress),
        under = { if (space != null) SmoothBar(space.used / space.all.toFloat(), Modifier.padding(top = Space.xs)) },
    )
}
