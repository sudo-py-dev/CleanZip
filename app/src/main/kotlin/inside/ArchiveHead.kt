package com.cleanfolder.app.inside

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import com.cleanfolder.app.R
import com.cleanfolder.app.desk.Inside
import com.cleanfolder.app.desk.Opened
import com.cleanfolder.app.home.gliding
import com.cleanfolder.app.ui.BIG_TEXT
import com.cleanfolder.app.ui.short
import com.cleanfolder.app.ui.sizeText
import com.cleanfolder.app.ui.softCard
import com.cleanfolder.app.ui.theme.Size
import com.cleanfolder.app.ui.theme.Space
import com.cleanfolder.app.files.Space as Room

/** What comes out of the archive now: all of it, or what is chosen. */
internal fun Inside.sizeOut(chosen: Set<Int>) =
    if (chosen.isEmpty()) contents.size else contents.files.sumOf { if (it.index in chosen) it.size ?: 0 else 0 }

/** Only this makes an archive different from a folder: how big it is now, how big it becomes, and how much is free. */
@Composable
internal fun ArchiveHead(
    opened: Opened,
    inside: Inside,
    room: Room?,
) = Column(Modifier.softCard().padding(Space.l, Space.m), Arrangement.spacedBy(Space.s)) {
    val colors = MaterialTheme.colorScheme
    val now = inside.contents.weight
    val out = inside.sizeOut(opened.chosen)
    val free = room?.let { it.all - it.used }
    val isTight = free != null && out > free
    val space = free?.let { stringResource(if (isTight) R.string.does_not_fit else R.string.it_fits, sizeText(it)) }
    val said = listOfNotNull(stringResource(R.string.sizes, sizeText(now), sizeText(out)), space).joinToString()
    val sizes =
        listOfNotNull(
            Triple(sizeText(now), stringResource(R.string.size_now), colors.onSurface),
            Triple(gliding(out), stringResource(R.string.size_extracted), colors.onSurface),
            free?.let {
                Triple(
                    sizeText(it),
                    stringResource(if (isTight) R.string.only_free else R.string.free),
                    if (isTight) colors.error else colors.onSurface,
                )
            },
        )
    Sizes(sizes, Modifier.clearAndSetSemantics { contentDescription = said })
    inside.contents.missing?.let {
        Text(
            stringResource(R.string.missing_part, short(it)),
            color = colors.error,
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

/** Beside each other, the last one at the end. With big text below each other. */
@Composable
private fun Sizes(
    sizes: List<Triple<String, String, Color>>,
    modifier: Modifier,
) {
    if (LocalDensity.current.fontScale >= BIG_TEXT) {
        return Column(modifier, Arrangement.spacedBy(Space.s)) { sizes.forEach { Amount(it) } }
    }
    Row(modifier.fillMaxWidth(), Arrangement.spacedBy(Space.m), Alignment.CenterVertically) {
        sizes.forEachIndexed { n, one ->
            if (n == 1) {
                val color = MaterialTheme.colorScheme.onSurfaceVariant
                Icon(painterResource(R.drawable.ic_chevron_right), null, Modifier.size(Size.iconSmall), color)
            }
            if (n == 2) Spacer(Modifier.weight(1f))
            Amount(one, if (n == 2) Alignment.End else Alignment.Start)
        }
    }
}

@Composable
private fun Amount(
    one: Triple<String, String, Color>,
    side: Alignment.Horizontal = Alignment.Start,
) = Column(horizontalAlignment = side) {
    val (size, name, color) = one
    Text(size, color = color, maxLines = 1, style = MaterialTheme.typography.titleMedium)
    Text(
        name,
        color = if (color == MaterialTheme.colorScheme.error) color else MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        style = MaterialTheme.typography.bodyMedium,
    )
}
