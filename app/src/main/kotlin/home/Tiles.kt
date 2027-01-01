package com.cleanzip.app.home

import androidx.annotation.DrawableRes
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.cleanzip.app.R
import com.cleanzip.app.desk.Home
import com.cleanzip.app.files.Group
import com.cleanzip.app.ui.BIG_TEXT
import com.cleanzip.app.ui.givesWay
import com.cleanzip.app.ui.theme.Corner
import com.cleanzip.app.ui.theme.KindColors
import com.cleanzip.app.ui.theme.Size
import com.cleanzip.app.ui.theme.Space

private class Tile(
    val name: String,
    @param:DrawableRes val icon: Int,
    val color: Color,
    /** Null: it is not known yet. */
    val fact: String?,
    val onPress: () -> Unit,
)

/** Two beside each other. With big text each has the whole line. */
@Composable
internal fun Tiles(
    home: Home,
    bin: Long?,
    actions: HomeActions,
) {
    val sight = home.sight
    val kinds =
        (Group.entries - Group.RECENT).map { group ->
            val size = sight?.let { gliding(it.sizes[group] ?: 0) }
            Tile(stringResource(group.text), group.icon, group.color, size) { actions.onGroup(group) }
        }
    val downloads = sight?.let { gliding(it.downloads) }
    val apps =
        when {
            home.appSize != null -> gliding(home.appSize)
            sight != null -> pluralStringResource(R.plurals.app_count, home.apps, home.apps)
            else -> null
        }
    val all =
        listOf(
            Tile(
                stringResource(R.string.downloads),
                R.drawable.ic_download,
                KindColors.cache,
                downloads,
                actions.onDownloads,
            ),
        ) + kinds +
            Tile(stringResource(R.string.apps), R.drawable.ic_apps, KindColors.app, apps, actions.onApps) +
            Tile(
                stringResource(R.string.bin),
                R.drawable.ic_delete,
                KindColors.apps,
                bin?.let { gliding(it) } ?: stringResource(R.string.is_empty),
                actions.onBin,
            )
    val beside = if (LocalDensity.current.fontScale >= BIG_TEXT) 1 else 2
    Column(Modifier.padding(horizontal = Space.l), Arrangement.spacedBy(Space.s)) {
        all.chunked(beside).forEach { line ->
            Row(Modifier.height(IntrinsicSize.Max), Arrangement.spacedBy(Space.s)) {
                line.forEach { TileCard(it, Modifier.weight(1f).fillMaxHeight()) }
            }
        }
    }
}

@Composable
private fun TileCard(
    tile: Tile,
    modifier: Modifier,
) {
    val touch = remember { MutableInteractionSource() }
    Surface(
        tile.onPress,
        modifier.givesWay(touch),
        shape = RoundedCornerShape(Corner.card),
        color = MaterialTheme.colorScheme.surfaceContainer,
        interactionSource = touch,
    ) {
        Row(
            Modifier.heightIn(min = Size.row).padding(Space.m, Space.s),
            Arrangement.spacedBy(Space.m),
            Alignment.CenterVertically,
        ) {
            Icon(painterResource(tile.icon), null, Modifier.size(Size.icon), tile.color)
            Column {
                Text(tile.name, style = MaterialTheme.typography.bodyLarge)
                // The place is kept, so nothing moves when it is known
                Text(
                    tile.fact.orEmpty(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
    }
}
