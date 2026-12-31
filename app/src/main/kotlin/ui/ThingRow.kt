package com.cleanzip.app.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import com.cleanzip.app.ui.theme.Corner
import com.cleanzip.app.ui.theme.Size
import com.cleanzip.app.ui.theme.Space

/** The colors of one line. The cover of an open archive has other ones. */
class RowInk(
    val text: Color,
    val quiet: Color,
    val icon: Color,
    val box: Color,
)

@Composable
fun rowInk() = MaterialTheme.colorScheme.run { RowInk(onSurface, onSurfaceVariant, secondary, secondaryContainer) }

/**
 * A file or folder, on the phone or in an archive: its icon in a box, its name, and one fact. More about it can stand
 * [under] the name. In a card, which has its own edge, the [inset] is 0.
 */
@Composable
fun ThingRow(
    @DrawableRes icon: Int,
    name: String,
    fact: String?,
    modifier: Modifier = Modifier,
    ink: RowInk = rowInk(),
    inset: Dp = Space.s,
    under: @Composable ColumnScope.() -> Unit = {},
    end: @Composable RowScope.() -> Unit = {},
) = Row(
    modifier.heightIn(min = Size.row).padding(horizontal = inset, vertical = Space.xs),
    Arrangement.spacedBy(Space.m),
    Alignment.CenterVertically,
) {
    Box(Modifier.size(Size.badge).background(ink.box, RoundedCornerShape(Corner.icon)), Alignment.Center) {
        Icon(painterResource(icon), null, Modifier.size(Size.icon), ink.icon)
    }
    // With big text the fact goes under the name, or no name could be read
    val isBig = LocalDensity.current.fontScale >= BIG_TEXT
    Column(Modifier.weight(1f)) {
        Name(name, ink)
        if (isBig) Fact(fact, ink)
        under()
    }
    if (!isBig) Fact(fact, ink)
    end()
}

@Composable
private fun Name(
    name: String,
    ink: RowInk,
) = Text(
    together(name),
    color = ink.text,
    overflow = TextOverflow.MiddleEllipsis,
    maxLines = 1,
    style = MaterialTheme.typography.titleMedium,
)

@Composable
private fun Fact(
    fact: String?,
    ink: RowInk,
) {
    if (fact != null) Text(fact, color = ink.quiet, maxLines = 1, style = MaterialTheme.typography.bodyMedium)
}

/** Where something is, when its name alone does not tell. The end of the way says the most. */
@Composable
fun PlaceOf(
    path: String,
    style: TextStyle = MaterialTheme.typography.bodySmall,
) = Text(
    path,
    color = MaterialTheme.colorScheme.onSurfaceVariant,
    overflow = TextOverflow.StartEllipsis,
    maxLines = 1,
    style = style,
)
