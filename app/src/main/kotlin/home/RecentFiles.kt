package com.cleanfolder.app.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import com.cleanfolder.app.R
import com.cleanfolder.app.files.Item
import com.cleanfolder.app.opening.BigFace
import com.cleanfolder.app.opening.faced
import com.cleanfolder.app.ui.theme.Corner
import com.cleanfolder.app.ui.theme.Size
import com.cleanfolder.app.ui.theme.Space
import com.cleanfolder.app.ui.together

/** As pictures, and the others with the icon of their kind. */
@Composable
internal fun RecentFiles(
    /** Null: nobody looked for them yet. */
    items: List<Item>?,
    onItem: (Item) -> Unit,
) = when {
    items == null ->
        Row(Modifier.padding(horizontal = Space.l), Arrangement.spacedBy(Space.s)) {
            val soft = MaterialTheme.colorScheme.surfaceContainer
            repeat(
                2,
            ) { Box(Modifier.size(Size.recentWide, Size.recentHigh).background(soft, RoundedCornerShape(Corner.card))) }
        }
    items.isEmpty() ->
        Text(
            stringResource(R.string.no_recent),
            Modifier.padding(Space.l, Space.s),
            MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium,
        )
    else ->
        LazyRow(
            contentPadding = PaddingValues(horizontal = Space.l),
            horizontalArrangement = Arrangement.spacedBy(Space.s),
        ) {
            items(items, key = { it.file.path }) { item -> Recent(item, Modifier.animateItem()) { onItem(item) } }
        }
}

@Composable
private fun Recent(
    item: Item,
    modifier: Modifier,
    onPress: () -> Unit,
) = Surface(
    onPress,
    modifier.width(Size.recentWide),
    shape = RoundedCornerShape(Corner.card),
    color = MaterialTheme.colorScheme.background,
) {
    Column {
        val shape = RoundedCornerShape(Corner.card)
        BigFace(item.faced(), Modifier.fillMaxWidth().height(Size.recentHigh).clip(shape))
        Text(
            together(item.file.name),
            Modifier.padding(vertical = Space.xs),
            overflow = TextOverflow.MiddleEllipsis,
            maxLines = 1,
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}
