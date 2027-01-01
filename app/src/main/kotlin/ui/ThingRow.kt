package com.cleanfolder.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import com.cleanfolder.app.files.Wanted
import com.cleanfolder.app.ui.theme.Size
import com.cleanfolder.app.ui.theme.Space

/** The colors of one line. What is new or wrong has other ones. */
class RowInk(
    val text: Color,
    val quiet: Color,
)

@Composable
fun rowInk() = MaterialTheme.colorScheme.run { RowInk(onSurface, onSurfaceVariant) }

/**
 * A file or folder, on the phone or in an archive: its icon, its name, and a fact under it. More can stand [under]
 * that. [end] is an icon or a box, whose own empty space reaches the edge.
 */
@Composable
fun ThingRow(
    icon: @Composable () -> Unit,
    name: String,
    fact: String?,
    modifier: Modifier = Modifier,
    ink: RowInk = rowInk(),
    under: @Composable ColumnScope.() -> Unit = {},
    end: (@Composable RowScope.() -> Unit)? = null,
) = Row(
    modifier
        .fillMaxWidth()
        .heightIn(min = Size.row)
        .padding(Space.l, Space.s, if (end == null) Space.l else Space.xs, Space.s),
    Arrangement.spacedBy(Space.m),
    Alignment.CenterVertically,
) {
    Box(Modifier.size(Size.lead), Alignment.CenterStart) { icon() }
    Column(Modifier.weight(1f)) {
        NameLine(name, ink.text)
        if (!fact.isNullOrEmpty()) {
            Text(fact, color = ink.quiet, maxLines = 2, style = MaterialTheme.typography.bodyMedium)
        }
        under()
    }
    end?.invoke(this)
}

/** What a person searches now. Each name shows it in another color. */
val LocalWanted = compositionLocalOf<Wanted?> { null }

/** The name of a file on one line. What does not fit is left out in the middle, so its kind stays. */
@Composable
fun NameLine(
    name: String,
    color: Color = Color.Unspecified,
) {
    val shown = together(name)
    val mark = SpanStyle(MaterialTheme.colorScheme.secondary, fontWeight = FontWeight.Bold)
    val marks =
        LocalWanted.current
            ?.placesIn(shown)
            .orEmpty()
            .map { AnnotatedString.Range(mark, it.first, it.last + 1) }
    Text(
        AnnotatedString(shown, marks),
        color = color,
        overflow = TextOverflow.MiddleEllipsis,
        maxLines = 1,
        style = MaterialTheme.typography.bodyLarge,
    )
}

/** Where something is, when its name alone does not tell. The end of the way says the most. */
@Composable
fun PlaceOf(
    path: String,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.bodyMedium,
    color: Color = MaterialTheme.colorScheme.onSurfaceVariant,
) = Text(
    path,
    modifier,
    color = color,
    overflow = TextOverflow.StartEllipsis,
    maxLines = 1,
    style = style,
)
